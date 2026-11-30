package com.Hospital.api.integration.msgraph;

import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.microsoft.graph.authentication.TokenCredentialAuthProvider;
import com.microsoft.graph.models.*;
import com.microsoft.graph.requests.GraphServiceClient;
import com.Hospital.api.common.exception.BadRequestException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Request;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
public class MSGraphServicesImpl implements IMSGraphServices {

    private final Environment environment;
    private final JavaMailSender emailSender;

    @Value("${mail.from-address}")
    private String fromAddress;

    @Value("${ms.graph.license-sku-id}")
    private String licenseSkuId;

    public MSGraphServicesImpl(Environment environment, JavaMailSender emailSender) {
        this.environment = environment;
        this.emailSender = emailSender;
    }

    @Override
    public String createMSGraphUser(String fullName, String email, String password) {
        try {
            final GraphServiceClient<Request> graphClient = createClient();

            User user = new User();
            user.displayName = fullName;
            user.mailNickname = email.split("@")[0];
            user.userPrincipalName = email;
            user.accountEnabled = true;

            PasswordProfile passwordProfile = new PasswordProfile();
            passwordProfile.forceChangePasswordNextSignIn = true;
            passwordProfile.password = password;

            user.passwordProfile = passwordProfile;
            user.usageLocation = "VN";

            User result = graphClient.users()
                    .buildRequest()
                    .post(user);

            if (result.id == null) {
                throw new BadRequestException("An error occurred while creating user");
            }

            String userId = result.id;

            LinkedList<AssignedLicense> addLicensesList = new LinkedList<>();
            AssignedLicense addLicenses = new AssignedLicense();
            addLicenses.disabledPlans = new LinkedList<>();
            addLicenses.skuId = UUID.fromString(licenseSkuId);
            addLicensesList.add(addLicenses);

            LinkedList<UUID> removeLicensesList = new LinkedList<>();

            Objects.requireNonNull(graphClient.users().byId(userId))
                    .assignLicense(UserAssignLicenseParameterSet
                            .newBuilder()
                            .withAddLicenses(addLicensesList)
                            .withRemoveLicenses(removeLicensesList)
                            .build())
                    .buildRequest()
                    .post();

            return userId;
        } catch (Exception e) {
            log.error("Failed to create MS Graph user for email {}", email, e);
            return null;
        }
    }

    @Override
    public boolean sendEmail(String recipient, String subject, String content) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(content);
            emailSender.send(message);
            return true;
        } catch (Exception e) {
            log.error("Failed to send email to {}", recipient, e);
            return false;
        }
    }

    @Override
    public boolean sendHtmlEmail(String recipient, String subject, String html) {
        try {
            MimeMessage message = emailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(html, true);
            emailSender.send(message);
            return true;
        } catch (Exception e) {
            log.error("Failed to send email to {}", recipient, e);
            return false;
        }
    }

    private GraphServiceClient<Request> createClient() {
        final String clientId = environment.getProperty("ms.graph.client-id");
        final String tenantId = environment.getProperty("ms.graph.tenant-id");
        final String clientSecret = environment.getProperty("ms.graph.secret");

        final List<String> scopes = List.of("https://graph.microsoft.com/.default");

        final ClientSecretCredential credential = new ClientSecretCredentialBuilder()
                .clientId(clientId)
                .tenantId(tenantId)
                .clientSecret(clientSecret)
                .build();

        final TokenCredentialAuthProvider authProvider = new TokenCredentialAuthProvider(scopes, credential);

        return GraphServiceClient
                .builder()
                .authenticationProvider(authProvider)
                .buildClient();
    }
}