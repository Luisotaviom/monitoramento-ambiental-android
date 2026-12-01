package br.unisc.monitoramento.camera;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/** Arquivos de foto no armazenamento privado do app, com coordenadas no EXIF (AM-05). */
public final class CameraHelper {

    private CameraHelper() {
    }

    public static File novoArquivo(Context contexto) throws IOException {
        File dir = new File(contexto.getFilesDir(), "fotos");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Falha ao criar a pasta de fotos.");
        }
        return new File(dir, UUID.randomUUID() + ".jpg");
    }

    public static Uri uri(Context contexto, File arquivo) {
        return FileProvider.getUriForFile(contexto,
                contexto.getPackageName() + ".fileprovider", arquivo);
    }

    public static void anexarMetadados(String fotoPath, double latitude, double longitude)
            throws IOException {
        ExifInterface exif = new ExifInterface(fotoPath);
        exif.setLatLong(latitude, longitude);
        exif.saveAttributes();
    }

    /** Miniatura já girada conforme o EXIF, para não estourar a memória. */
    public static Bitmap miniatura(String fotoPath, int larguraMaxima) {
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(fotoPath, opcoes);
        opcoes.inSampleSize = 1;
        while (opcoes.outWidth / opcoes.inSampleSize > larguraMaxima) {
            opcoes.inSampleSize *= 2;
        }
        opcoes.inJustDecodeBounds = false;
        Bitmap imagem = BitmapFactory.decodeFile(fotoPath, opcoes);
        if (imagem == null) {
            return null;
        }
        try {
            int graus = new ExifInterface(fotoPath).getRotationDegrees();
            if (graus != 0) {
                Matrix giro = new Matrix();
                giro.postRotate(graus);
                imagem = Bitmap.createBitmap(imagem, 0, 0,
                        imagem.getWidth(), imagem.getHeight(), giro, true);
            }
        } catch (IOException semExif) {
            return imagem;
        }
        return imagem;
    }
}
