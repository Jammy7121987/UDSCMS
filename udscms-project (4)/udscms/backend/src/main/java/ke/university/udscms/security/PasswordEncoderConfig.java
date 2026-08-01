package ke.university.udscms.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.Map;

/**
 * Password hashing configuration (UDSCMS-013 Section 5: Argon2id preferred,
 * BCrypt supported). Uses a delegating encoder so existing BCrypt hashes
 * (e.g. the seeded default administrator) keep validating while all new
 * passwords are hashed with Argon2id.
 */
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        String encodingId = "argon2";
        Map<String, PasswordEncoder> encoders = new HashMap<>();
        encoders.put(encodingId, Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8());
        encoders.put("bcrypt", new BCryptPasswordEncoder(12));

        var delegating = new org.springframework.security.crypto.password.DelegatingPasswordEncoder(encodingId, encoders);
        delegating.setDefaultPasswordEncoderForMatches(encoders.get("bcrypt"));
        return delegating;
    }
}
