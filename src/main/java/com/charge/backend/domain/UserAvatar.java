package com.charge.backend.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Photo de profil, stockée à part de {@link User} pour ne jamais être chargée avec l'utilisateur.
 * Pas de @Lob : sur PostgreSQL il produirait un « oid » ; ici Hibernate choisit bytea (PostgreSQL)
 * ou mediumblob (MySQL) selon la longueur déclarée.
 */
@Entity
@Table(name = "user_avatars")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAvatar {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 32)
    private String contentType;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false, length = 2_097_152)
    private byte[] data;
}
