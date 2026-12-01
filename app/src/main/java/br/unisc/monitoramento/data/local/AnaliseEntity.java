package br.unisc.monitoramento.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** Análise de água registrada no aparelho. */
@Entity(tableName = "analises")
public class AnaliseEntity {
    @PrimaryKey
    @NonNull
    public String uuidLocal = "";
    public String pontoId;
    public String parametro;
    public double valor;
    public String dataColeta;
    public String laudo;
    public String autorId;
    public String autorNome;
    public boolean sincronizado;
}
