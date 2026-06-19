package com.brightsso.auth.mfa;

import com.brightsso.identity.domain.AuditableEntity;
import com.brightsso.identity.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "user_mfa",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_mfa_user_id", columnNames = "user_id")
)
public class UserMfa extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "encrypted_secret", nullable = false, length = 512)
    private String encryptedSecret;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = false;

    @Column(name = "mfa_type", nullable = false, length = 20)
    private String mfaType = MfaType.TOTP.name();

    @Column(name = "phone_number", length = 32)
    private String phoneNumber;

    protected UserMfa() {
    }

    public UserMfa(User user, String encryptedSecret) {
        this.user = user;
        this.encryptedSecret = encryptedSecret;
    }

    public User getUser() {
        return user;
    }

    public String getEncryptedSecret() {
        return encryptedSecret;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public MfaType getMfaType() {
        return MfaType.valueOf(mfaType);
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void enable() {
        this.enabled = true;
    }

    public void enable(MfaType type) {
        this.mfaType = type.name();
        this.enabled = true;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public void updateSecret(String encryptedSecret) {
        this.encryptedSecret = encryptedSecret;
        this.enabled = false;
    }
}
