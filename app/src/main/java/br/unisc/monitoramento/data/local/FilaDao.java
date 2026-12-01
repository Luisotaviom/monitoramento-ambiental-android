package br.unisc.monitoramento.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface FilaDao {

    /** Devolve -1 quando o uuid já existe, sem sobrescrever. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long inserir(RegistroEntity registro);

    @Update
    void atualizar(RegistroEntity registro);

    /** Só altera se ninguém editou o registro desde {@code atualizadoEm}. */
    @Query("UPDATE registros SET status = :status, erro = :erro, versaoBase = :versao, "
            + "sincronizadoEm = :sincronizadoEm "
            + "WHERE uuidLocal = :uuid AND atualizadoEm = :atualizadoEm")
    void marcar(String uuid, long atualizadoEm, String status, String erro, int versao,
                Long sincronizadoEm);

    @Query("SELECT * FROM registros WHERE autorId = :autorId ORDER BY criadoEm DESC")
    List<RegistroEntity> doAutor(String autorId);

    @Query("SELECT * FROM registros WHERE uuidLocal = :uuid")
    RegistroEntity porUuid(String uuid);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void inserirAnalise(AnaliseEntity analise);

    @Update
    void atualizarAnalise(AnaliseEntity analise);

    @Query("SELECT * FROM analises WHERE autorId = :autorId")
    List<AnaliseEntity> analisesDoAutor(String autorId);
}
