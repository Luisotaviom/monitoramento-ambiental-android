package br.unisc.monitoramento.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Linha da fila local de formulários (AM-04). */
@Entity(tableName = "registros")
public class RegistroEntity {
    @PrimaryKey
    @NonNull
    public String uuidLocal = "";
    public String pontoId;
    public String projetoId;
    public String camposJson;
    public double latitude;
    public double longitude;
    public String fotoPath;
    public long criadoEm;
    public long atualizadoEm;
    public Long sincronizadoEm;
    public String status;
    public String autorId;
    public String autorNome;
    public int versaoBase;
    public String erro;
}
