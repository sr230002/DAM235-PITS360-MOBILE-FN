package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.dramos.pits360.data.entity.OrdenEntity;

import java.util.List;

@Dao
public interface OrdenDao {

    @Query("SELECT * FROM ordenes")
    LiveData<List<OrdenEntity>> observeAll();

    @Query("SELECT * FROM ordenes")
    List<OrdenEntity> getAll();

    @Query("SELECT * FROM ordenes WHERE usuario_id = :usuarioId")
    List<OrdenEntity> getAllByUsuario(String usuarioId);

    @Query("SELECT * FROM ordenes WHERE tecnicoId = :tecnicoId")
    List<OrdenEntity> getAllByTecnico(String tecnicoId);

    @Query("SELECT * FROM ordenes WHERE id = :id")
    OrdenEntity getById(String id);

    @Query("SELECT * FROM ordenes WHERE vehiculoId = :vehiculoId")
    List<OrdenEntity> getByVehiculo(String vehiculoId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(OrdenEntity orden);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<OrdenEntity> ordenes);

    @Update
    void update(OrdenEntity orden);

    @Query("DELETE FROM ordenes WHERE id = :id")
    void delete(String id);

    @Query("DELETE FROM ordenes")
    void deleteAll();
}
