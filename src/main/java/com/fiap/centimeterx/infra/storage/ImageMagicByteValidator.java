package com.fiap.centimeterx.infra.storage;

import com.fiap.centimeterx.infra.errors.exceptions.InvalidUploadException;
import org.springframework.stereotype.Component;

/**
 * Valida que o conteúdo do upload é realmente uma imagem JPEG ou PNG, conferindo
 * os magic bytes (assinatura do arquivo), e não apenas a extensão ou o
 * content-type informado pelo cliente, que são facilmente forjáveis (Cybersecurity).
 */
@Component
public class ImageMagicByteValidator {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    /**
     * Detecta o tipo real da imagem pelos magic bytes.
     *
     * @return content-type detectado (image/jpeg ou image/png)
     * @throws InvalidUploadException se não for uma imagem JPEG/PNG válida
     */
    public String detectContentType(byte[] content) {
        if (content == null || content.length < 8) {
            throw new InvalidUploadException("Arquivo de imagem ausente ou muito pequeno.");
        }
        if (startsWith(content, JPEG)) {
            return "image/jpeg";
        }
        if (startsWith(content, PNG)) {
            return "image/png";
        }
        throw new InvalidUploadException("O arquivo enviado não é uma imagem JPEG ou PNG válida.");
    }

    public String extensionFor(String contentType) {
        return "image/png".equals(contentType) ? "png" : "jpg";
    }

    private boolean startsWith(byte[] content, byte[] signature) {
        if (content.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (content[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
