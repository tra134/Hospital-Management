package com.Hospital.api.integration.msgraph;

public interface IMSGraphServices {

    String createMSGraphUser(String fullName, String email, String password);

    boolean sendEmail(String recipient, String subject, String content);

    boolean sendHtmlEmail(String recipient, String subject, String html);
}