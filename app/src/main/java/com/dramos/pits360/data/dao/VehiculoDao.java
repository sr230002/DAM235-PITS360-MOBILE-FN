package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.dramos.pits360.data.entity.VehiculoEntity;

import java.util.List;

@Dao
public interface VehiculoDao {

    @Query("SELECT * FROM vehiculos WHERE estado_sincronizacion != 'PENDING_DELETE'")
    LiveData<List<VehiculoEntity>> observeAll();

    @Query("SELECT * FROM vehiculos WHERE estado_sincronizacion != 'PENDING_DELETE'")
    List<VehiculoEntity> getAll();

    @Query("SELECT * FROM vehiculos WHERE estado_sincronizacion != 'PENDING_DELETE' AND usuario_id = :usuarioId")
    List<VehiculoEntity> getAllByUsuario(String usuarioId);

    @Query("SELECT * FROM vehiculos WHERE estado_sincronizacion != 'SYNCED'")
    List<VehiculoEntity> getPendientes();

    @Query("SELECT COUNT(*) FROM vehiculos WHERE estado_sincronizacion != 'SYNCED'")
    int countPendientes();

    @Query("SELECT * FROM vehiculos WHERE id = :id")
    VehiculoEntity getById(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(VehiculoEntity vehiculo);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<VehiculoEntity> vehiculos);

    @Update
    void update(VehiculoEntity vehiculo);

    @Query("DELETE FROM vehiculos WHERE id = :id")
    void delete(String id);
}
