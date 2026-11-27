package br.unisc.monitoramento.camera;

import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CameraHelper {

    private final Context context;
    private String ultimoFotoPath;

    public CameraHelper(Context context) {
        this.context = context.getApplicationContext();
    }

    public Uri prepararDestinoFoto(String pontoId) throws IOException {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String prefixo = (pontoId == null || pontoId.isEmpty()) ? "ponto" : pontoId;
        File dir = new File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES), "fotos");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Falha ao criar diretório de fotos");
        }
        File arquivo = new File(dir, prefixo + "_" + timestamp + ".jpg");
        ultimoFotoPath = arquivo.getAbsolutePath();
        String authority = context.getPackageName() + ".fileprovider";
        return FileProvider.getUriForFile(context, authority, arquivo);
    }

    public void anexarMetadados(String fotoPath, double latitude, double longitude) {
        if (fotoPath == null || fotoPath.isEmpty()) {
            return;
        }
        try {
            ExifInterface exif = new ExifInterface(fotoPath);
            exif.setLatLong(latitude, longitude);
            exif.saveAttributes();
        } catch (IOException ignored) {
            // Mantém o arquivo salvo mesmo se EXIF não puder ser gravado em algum dispositivo
        }
    }

    public String getUltimoFotoPath() {
        return ultimoFotoPath;
    }
}