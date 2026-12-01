package br.unisc.monitoramento.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

/** Banco SQLite privado do app. O backup automático está desligado no manifesto. */
@Database(entities = {RegistroEntity.class, AnaliseEntity.class}, version = 1, exportSchema = false)
public abstract class BancoLocal extends RoomDatabase {

    public abstract FilaDao fila();

    public static BancoLocal criar(Context contexto) {
        return Room.databaseBuilder(contexto, BancoLocal.class, "monitoramento.db").build();
    }
}
