package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.dramos.pits360.data.entity.OrdenEventoEntity;

import java.util.List;

@Dao
public interface OrdenEventoDao {

    @Query("SELECT * FROM orden_eventos WHERE orden_id = :ordenId")
    LiveData<List<OrdenEventoEntity>> observeByOrden(String ordenId);

    @Query("SELECT * FROM orden_eventos WHERE orden_id = :ordenId")
    List<OrdenEventoEntity> getByOrden(String ordenId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<OrdenEventoEntity> eventos);

    @Query("DELETE FROM orden_eventos")
    void deleteAll();
}
