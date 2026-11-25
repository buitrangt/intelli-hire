package org.intellihire.authservice.profile.usecase;

import lombok.RequiredArgsConstructor;
import org.intellihire.authservice.profile.adapter.repository.UserProfileRepository;
import org.intellihire.authservice.profile.adapter.storage.AvatarStorage;
import org.intellihire.authservice.profile.domain.ProfileNotFoundException;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfileAvatarService {
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_DIMENSION = 4096;
    private static final int AVATAR_DIMENSION = 512;
    private static final Set<String> FORMATS = Set.of("jpeg", "png");

    private final UserProfileRepository profiles;
    private final AvatarStorage storage;

    @Transactional
    public void upload(Long accountId, InputStream file, long size) {
        byte[] png = normalizeImage(file, size);
        var profile = profiles.findByAccountIdForUpdate(accountId)
                .orElseThrow(() -> new ProfileNotFoundException(accountId));
        String oldKey = profile.getAvatarObjectKey();
        String newKey = accountId + "/" + UUID.randomUUID() + ".png";

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.delete(oldKey);
            }

            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) storage.delete(newKey);
            }
        });
        storage.put(newKey, png);
        profile.setAvatarObjectKey(newKey);
    }

    @Transactional(readOnly = true)
    public byte[] get(Long accountId) {
        var profile = profiles.findByAccountId(accountId)
                .orElseThrow(() -> new ProfileNotFoundException(accountId));
        if (profile.getAvatarObjectKey() == null) {
            throw new BaseException(ErrorCode.AVATAR_NOT_FOUND);
        }
        return storage.get(profile.getAvatarObjectKey(), MAX_BYTES);
    }

    private byte[] normalizeImage(InputStream file, long size) {
        if (size <= 0 || size > MAX_BYTES) {
            throw new BaseException(ErrorCode.AVATAR_INVALID_IMAGE);
        }
        try (var input = new MemoryCacheImageInputStream(file)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new BaseException(ErrorCode.AVATAR_INVALID_IMAGE);
            }
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (!FORMATS.contains(reader.getFormatName().toLowerCase(Locale.ROOT))) {
                    throw new BaseException(ErrorCode.AVATAR_INVALID_IMAGE);
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > MAX_DIMENSION || height > MAX_DIMENSION) {
                    throw new BaseException(ErrorCode.AVATAR_INVALID_IMAGE);
                }

                double scale = Math.min(1, (double) AVATAR_DIMENSION / Math.max(width, height));
                var image = new BufferedImage(Math.max(1, (int) (width * scale)),
                        Math.max(1, (int) (height * scale)), BufferedImage.TYPE_INT_ARGB);
                var graphics = image.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.drawImage(reader.read(0), 0, 0, image.getWidth(), image.getHeight(), null);
                } finally {
                    graphics.dispose();
                }
                var output = new ByteArrayOutputStream();
                ImageIO.write(image, "png", output);
                return output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new BaseException(ErrorCode.AVATAR_INVALID_IMAGE, e);
        }
    }
}
