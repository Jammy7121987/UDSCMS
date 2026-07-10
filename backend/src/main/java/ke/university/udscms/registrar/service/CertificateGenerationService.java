package ke.university.udscms.registrar.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.registrar.entity.Certificate;
import ke.university.udscms.registrar.repository.CertificateRepository;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.student.entity.Student;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Year;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * SUC-004 "Generate Clearance Certificate" (UDSCMS-004 architect review),
 * FR-050, UDSCMS-013 Section 19 Certificate Security: unique certificate
 * number, QR code, verification URL, issue timestamp, registrar identity,
 * tamper-evident (rendered, non-editable) PDF.
 */
@Service
public class CertificateGenerationService {

    private final CertificateRepository certificateRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final AuditService auditService;

    @Value("${udscms.certificate.storage-path}")
    private String storagePath;

    @Value("${udscms.certificate.verification-base-url}")
    private String verificationBaseUrl;

    public CertificateGenerationService(CertificateRepository certificateRepository,
                                         ClearanceRequestRepository clearanceRequestRepository,
                                         AuditService auditService) {
        this.certificateRepository = certificateRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Certificate generate(UUID requestId) {
        if (certificateRepository.findByRequestId(requestId).isPresent()) {
            throw new BusinessRuleException("A certificate has already been generated for this request.");
        }

        ClearanceRequest request = clearanceRequestRepository.findById(requestId)
                .orElseThrow(() -> new EntityNotFoundException("Clearance Request", requestId));

        if (!"CLEARED".equals(request.getCurrentState())) {
            throw new BusinessRuleException("Certificate can only be generated for a fully cleared request.");
        }

        Student student = request.getStudent();
        String certificateNumber = generateCertificateNumber();
        String verificationUrl = verificationBaseUrl + "/" + certificateNumber;

        try {
            Files.createDirectories(Path.of(storagePath));

            String qrBase64 = generateQrCodeBase64(verificationUrl);
            byte[] pdfBytes = renderCertificatePdf(student, certificateNumber, verificationUrl, qrBase64);

            Path pdfPath = Path.of(storagePath, certificateNumber.replace("/", "_") + ".pdf");
            Files.write(pdfPath, pdfBytes);

            Certificate certificate = new Certificate();
            certificate.setRequestId(requestId);
            certificate.setCertificateNumber(certificateNumber);
            certificate.setGeneratedBy(CurrentUser.getCurrentUserId());
            certificate.setQrCode(qrBase64);
            certificate.setPdfLocation(pdfPath.toString());
            certificateRepository.save(certificate);

            auditService.record("REGISTRAR", "CERTIFICATE_GENERATED", "CERTIFICATE", certificate.getCertificateId());
            return certificate;

        } catch (IOException | WriterException e) {
            throw new BusinessRuleException("Failed to generate the clearance certificate: " + e.getMessage());
        }
    }

    public byte[] getPdfBytes(UUID certificateId) {
        Certificate certificate = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new EntityNotFoundException("Certificate", certificateId));
        try {
            return Files.readAllBytes(Path.of(certificate.getPdfLocation()));
        } catch (IOException e) {
            throw new BusinessRuleException("Unable to read the stored certificate PDF.");
        }
    }

    private String generateCertificateNumber() {
        int year = Year.now().getValue();
        String prefix = "UDSCMS/" + year + "/";
        long countThisYear = certificateRepository.count() + 1;
        String candidate;
        AtomicInteger attempt = new AtomicInteger((int) countThisYear);
        do {
            candidate = prefix + String.format("%06d", attempt.getAndIncrement());
        } while (certificateRepository.existsByCertificateNumber(candidate));
        return candidate;
    }

    private String generateQrCodeBase64(String content) throws WriterException, IOException {
        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, 240, 240);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(MatrixToImageWriter.toBufferedImage(matrix), "PNG", out);
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    private byte[] renderCertificatePdf(Student student, String certificateNumber, String verificationUrl, String qrBase64)
            throws IOException {
        String html = """
                <html>
                <head><style>
                    body { font-family: sans-serif; text-align: center; padding: 60px; }
                    h1 { color: #1565C0; }
                    .cert-number { font-size: 14px; color: #555; margin-top: 40px; }
                    .qr { margin-top: 30px; }
                </style></head>
                <body>
                    <h1>University Digital Student Clearance Management System</h1>
                    <h2>Certificate of Clearance</h2>
                    <p>This certifies that</p>
                    <h2>%s</h2>
                    <p>Registration Number: %s</p>
                    <p>Programme: %s</p>
                    <p>has satisfactorily completed all graduation clearance requirements.</p>
                    <div class="qr"><img src="data:image/png;base64,%s" width="150" height="150"/></div>
                    <p class="cert-number">Certificate No: %s</p>
                    <p class="cert-number">Verify at: %s</p>
                </body>
                </html>
                """.formatted(
                escape(student.getFullName()),
                escape(student.getRegistrationNumber()),
                escape(student.getProgramme().getProgrammeName()),
                qrBase64,
                certificateNumber,
                verificationUrl
        );

        ByteArrayOutputStream os = new ByteArrayOutputStream();
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
        builder.withHtmlContent(html, null);
        builder.toStream(os);
        builder.run();
        return os.toByteArray();
    }

    private String escape(String value) {
        return value == null ? "" : value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
