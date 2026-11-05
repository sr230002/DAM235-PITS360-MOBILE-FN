package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.dramos.pits360.data.entity.PagoEntity;

import java.util.List;

@Dao
public interface PagoDao {

    @Query("SELECT * FROM pagos WHERE orden_id = :ordenId")
    LiveData<List<PagoEntity>> observeByOrden(String ordenId);

    @Query("SELECT * FROM pagos WHERE orden_id = :ordenId")
    List<PagoEntity> getByOrden(String ordenId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<PagoEntity> pagos);

    @Query("DELETE FROM pagos")
    void deleteAll();
}
