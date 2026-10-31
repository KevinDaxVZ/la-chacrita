package pe.lachacrita.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.service.MediaStorage;

/**
 * Guarda las fotos en disco (carpeta media/). Se identifica el formato por sus primeros bytes,
 * no por el nombre ni el Content-Type que manda el navegador, y el nombre final es aleatorio.
 */
@Service
public class LocalMediaStorage implements MediaStorage {

    private static final long MAX_BYTES = 12L * 1024 * 1024;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppProperties props;

    public LocalMediaStorage(AppProperties props) {
        this.props = props;
    }

    @Override
    public String save(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Elige una foto");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "La foto pesa demasiado (máximo 12 MB)");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(12);
            String ext = extension(head);
            if (ext == null) {
                throw ApiException.badRequest("El archivo no es una foto válida");
            }
            byte[] name = new byte[8];
            RANDOM.nextBytes(name);
            String filename = HexFormat.of().formatHex(name) + "." + ext;
            Path dir = Path.of(props.mediaDir(), folder);
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename).toAbsolutePath());
            return props.mediaUrl() + "/" + folder + "/" + filename;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la foto", e);
        }
    }

    /** JPEG, PNG o WebP según la "firma" del archivo. */
    static String extension(byte[] h) {
        if (h.length >= 3 && (h[0] & 0xff) == 0xFF && (h[1] & 0xff) == 0xD8 && (h[2] & 0xff) == 0xFF) {
            return "jpg";
        }
        if (h.length >= 8 && (h[0] & 0xff) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') {
            return "png";
        }
        if (h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
