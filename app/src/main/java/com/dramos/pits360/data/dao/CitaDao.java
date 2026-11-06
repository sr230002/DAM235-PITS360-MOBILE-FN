package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.dramos.pits360.data.entity.CitaEntity;

import java.util.List;

@Dao
public interface CitaDao {

    @Query("SELECT * FROM citas")
    LiveData<List<CitaEntity>> observeAll();

    @Query("SELECT * FROM citas")
    List<CitaEntity> getAll();

    @Query("SELECT * FROM citas WHERE usuario_id = :usuarioId")
    List<CitaEntity> getAllByUsuario(String usuarioId);

    @Query("SELECT * FROM citas WHERE id = :id")
    CitaEntity getById(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(CitaEntity cita);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<CitaEntity> citas);

    @Update
    void update(CitaEntity cita);

    @Query("DELETE FROM citas WHERE id = :id")
    void delete(String id);

    /** Cache completa: se vacia al cambiar de sesion, nunca por fila. */
    @Query("DELETE FROM citas")
    void deleteAll();
}
