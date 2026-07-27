package ke.university.udscms.registrar.controller;

import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.registrar.entity.Certificate;
import ke.university.udscms.registrar.repository.CertificateRepository;
import ke.university.udscms.registrar.service.CertificateGenerationService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * UDSCMS-009 Section 4 â€” STD-005 Download Certificate, plus a public
 * verification endpoint backing the QR code printed on each certificate
 * (UDSCMS-013 Section 19: "Digital Verification URL").
 */
@RestController
public class CertificateController {

    private final CertificateRepository certificateRepository;
    private final CertificateGenerationService certificateGenerationService;

    public CertificateController(CertificateRepository certificateRepository,
                                  CertificateGenerationService certificateGenerationService) {
        this.certificateRepository = certificateRepository;
        this.certificateGenerationService = certificateGenerationService;
    }

    @GetMapping("/certificates/{requestId}")
    public ResponseEntity<byte[]> download(@PathVariable UUID requestId) {
        Certificate certificate = certificateRepository.findByRequestId(requestId)
                .orElseThrow(() -> new EntityNotFoundException("Certificate", requestId));
        byte[] pdf = certificateGenerationService.getPdfBytes(certificate.getCertificateId());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + certificate.getCertificateNumber().replace("/", "_") + ".pdf\"")
                .body(pdf);
    }

    /** Public, unauthenticated verification endpoint referenced by the certificate's QR code. */
    @GetMapping("/certificates/verify/{certificateNumber}")
    public ResponseEntity<Map<String, Object>> verify(@PathVariable String certificateNumber) {
        return certificateRepository.findByCertificateNumber(certificateNumber)
                .map(cert -> ResponseEntity.ok(Map.<String, Object>of(
                        "valid", true,
                        "certificateNumber", cert.getCertificateNumber(),
                        "generatedDate", cert.getGeneratedDate())))
                .orElse(ResponseEntity.ok(Map.of("valid", false)));
    }
}
