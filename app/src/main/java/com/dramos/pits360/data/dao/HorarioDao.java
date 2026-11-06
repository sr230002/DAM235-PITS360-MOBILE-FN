package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.dramos.pits360.data.entity.HorarioEntity;

import java.util.List;

@Dao
public interface HorarioDao {

    @Query("SELECT * FROM horarios WHERE taller_id = :tallerId")
    LiveData<List<HorarioEntity>> observeByTaller(String tallerId);

    @Query("SELECT * FROM horarios WHERE taller_id = :tallerId")
    List<HorarioEntity> getByTaller(String tallerId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<HorarioEntity> horarios);

    @Query("DELETE FROM horarios")
    void deleteAll();

    @Query("DELETE FROM horarios WHERE taller_id = :tallerId")
    void deleteByTaller(String tallerId);
}
