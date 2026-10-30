package com.dramos.pits360.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.dramos.pits360.data.entity.TallerEntity;

import java.util.List;

@Dao
public interface TallerDao {

    @Query("SELECT * FROM talleres")
    LiveData<List<TallerEntity>> observeAll();

    @Query("SELECT * FROM talleres")
    List<TallerEntity> getAll();

    @Query("SELECT * FROM talleres WHERE id = :id")
    TallerEntity getById(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(TallerEntity taller);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<TallerEntity> talleres);

    @Update
    void update(TallerEntity taller);

    @Query("DELETE FROM talleres WHERE id = :id")
    void delete(String id);

    @Query("DELETE FROM talleres")
    void deleteAll();
}
