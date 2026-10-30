package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.dramos.pits360.data.entity.TecnicoEntity;

import java.util.List;

@Dao
public interface TecnicoDao {

    @Query("SELECT * FROM tecnicos")
    LiveData<List<TecnicoEntity>> observeAll();

    @Query("SELECT * FROM tecnicos")
    List<TecnicoEntity> getAll();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<TecnicoEntity> tecnicos);

    @Query("DELETE FROM tecnicos")
    void deleteAll();
}
