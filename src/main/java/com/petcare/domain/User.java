package com.petcare.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AccessLevel;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

@Entity
@EntityListeners(com.petcare.event.UserTimestampListener.class)
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 60)
    private String password;

    @Column(length = 20)
    private String phone;

    @Nationalized
    @Column(length = 200)
    private String street;

    @Nationalized
    @Column(length = 100)
    private String ward;

    @Nationalized
    @Column(length = 100)
    private String district;

    @Nationalized
    @Column(length = 100)
    private String city;

    /** Phiên bản riêng của hồ sơ, nullable để nâng cấp bảng cũ mà không đổi khóa nghiệp vụ. */
    private Long profileRevision;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public User(String fullName, String email, String password, String phone, Role role) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.phone = phone;
        this.role = role;
    }

    public void recordCreatedAt(LocalDateTime time) {
        if (createdAt == null) createdAt = time;
    }

    public ProfileAddress getAddress() { return new ProfileAddress(street, ward, district, city); }
}
