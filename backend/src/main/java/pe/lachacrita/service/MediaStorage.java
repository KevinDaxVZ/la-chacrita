package pe.lachacrita.service;

import org.springframework.web.multipart.MultipartFile;

/** Dónde se guardan las fotos subidas. Hoy en disco; se puede cambiar a S3/MinIO con otra implementación. */
public interface MediaStorage {

    /** Valida la foto, la guarda y devuelve su URL pública (/api/media/...). */
    String save(MultipartFile file, String folder);
}
