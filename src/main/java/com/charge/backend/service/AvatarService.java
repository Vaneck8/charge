package com.charge.backend.service;

import com.charge.backend.domain.Role;
import com.charge.backend.domain.User;
import com.charge.backend.domain.UserAvatar;
import com.charge.backend.exception.ForbiddenOperationException;
import com.charge.backend.exception.ResourceNotFoundException;
import com.charge.backend.repository.UserAvatarRepository;
import com.charge.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AvatarService {

    /** Le client redimensionne en ~512 px (quelques dizaines de Ko) ; 2 Mo est une borne large. */
    public static final int MAX_BYTES = 2 * 1024 * 1024;

    public record AvatarData(String contentType, byte[] data, long version) {}

    private final UserRepository userRepository;
    private final UserAvatarRepository avatarRepository;

    @Transactional
    public long save(Long userId, byte[] data) {
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Aucune image reçue.");
        }
        if (data.length > MAX_BYTES) {
            throw new IllegalArgumentException("Image trop lourde (2 Mo maximum).");
        }
        String contentType = sniff(data);
        if (contentType == null) {
            throw new IllegalArgumentException("Format d'image non pris en charge (JPEG, PNG ou WebP).");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + userId));
        avatarRepository.save(UserAvatar.builder().userId(userId).contentType(contentType).data(data).build());
        long version = System.currentTimeMillis();
        user.setAvatarVersion(version);
        userRepository.save(user);
        return version;
    }

    @Transactional
    public void delete(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + userId));
        if (avatarRepository.existsById(userId)) {
            avatarRepository.deleteById(userId);
        }
        user.setAvatarVersion(null);
        userRepository.save(user);
    }

    /** Lit la photo de {@code targetId} si {@code requesterId} a le droit de la voir. */
    @Transactional(readOnly = true)
    public AvatarData read(Long requesterId, Long targetId) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + requesterId));
        User target = userRepository.findById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + targetId));
        if (!canView(requester, target)) {
            throw new ForbiddenOperationException("Tu ne peux pas voir cette photo.");
        }
        UserAvatar avatar = avatarRepository.findById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Pas de photo de profil."));
        long version = target.getAvatarVersion() == null ? 0L : target.getAvatarVersion();
        return new AvatarData(avatar.getContentType(), avatar.getData(), version);
    }

    /** Soi-même, son préparateur, ses joueurs, et les autres joueurs du même préparateur (même effectif). */
    private boolean canView(User requester, User target) {
        if (Objects.equals(requester.getId(), target.getId())) return true;
        Long requesterCoach = requester.getRole() == Role.COACH ? requester.getId()
                : (requester.getCoach() == null ? null : requester.getCoach().getId());
        Long targetCoach = target.getRole() == Role.COACH ? target.getId()
                : (target.getCoach() == null ? null : target.getCoach().getId());
        return requesterCoach != null && requesterCoach.equals(targetCoach);
    }

    /** Détecte le vrai format via les premiers octets (on ne fait pas confiance au Content-Type envoyé). */
    static String sniff(byte[] d) {
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') {
            return "image/png";
        }
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
