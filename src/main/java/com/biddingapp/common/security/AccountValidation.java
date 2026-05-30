package com.biddingapp.common.security;

import java.util.Locale;
import java.util.regex.Pattern;

public final class AccountValidation {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9._-]{3,30}");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private AccountValidation() {
    }

    public static String validateLogin(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return "Vui long nhap tai khoan va mat khau.";
        }
        if (!USERNAME_PATTERN.matcher(username.trim()).matches()) {
            return "Ten dang nhap khong hop le.";
        }
        if (containsProtocolCharacter(password)) {
            return "Mat khau khong duoc chua dau cham phay hoac ky tu xuong dong.";
        }
        return null;
    }

    public static String validateRegistration(String fullName, String email, String username,
                                              String password, String role) {
        if (fullName == null || fullName.isBlank() || email == null || email.isBlank()
                || username == null || username.isBlank() || password == null || password.isBlank()
                || role == null || role.isBlank()) {
            return "Vui long dien day du thong tin.";
        }
        if (fullName.trim().length() < 2 || fullName.trim().length() > 120
                || containsProtocolCharacter(fullName)) {
            return "Ho va ten phai co tu 2 den 120 ky tu.";
        }
        if (!USERNAME_PATTERN.matcher(username.trim()).matches()) {
            return "Ten dang nhap phai co 3-30 ky tu: chu, so, dau cham, gach duoi hoac gach ngang.";
        }
        if (email.length() > 160 || !EMAIL_PATTERN.matcher(email.trim()).matches()
                || containsProtocolCharacter(email)) {
            return "Email khong hop le.";
        }
        if (password.length() < 6 || password.length() > 72 || containsProtocolCharacter(password)) {
            return "Mat khau phai co tu 6 den 72 ky tu va khong chua dau cham phay.";
        }
        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
        if (!normalizedRole.equals("SELLER") && !normalizedRole.equals("BIDDER")) {
            return "Chi co the dang ky vai tro Seller hoac Bidder.";
        }
        return null;
    }

    private static boolean containsProtocolCharacter(String value) {
        return value.contains(";") || value.contains("\n") || value.contains("\r");
    }
}
