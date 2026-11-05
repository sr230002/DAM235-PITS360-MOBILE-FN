package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.dramos.pits360.data.entity.ServicioEntity;

import java.util.List;

@Dao
public interface ServicioDao {

    @Query("SELECT * FROM servicios")
    LiveData<List<ServicioEntity>> observeAll();

    @Query("SELECT * FROM servicios")
    List<ServicioEntity> getAll();

    @Query("SELECT * FROM servicios WHERE id = :id")
    ServicioEntity getById(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(ServicioEntity servicio);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<ServicioEntity> servicios);

    @Update
    void update(ServicioEntity servicio);

    @Query("DELETE FROM servicios WHERE id = :id")
    void delete(String id);

    @Query("DELETE FROM servicios")
    void deleteAll();
}
