package com.dramos.pits360.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.dramos.pits360.data.entity.UserEntity;

import java.util.List;

@Dao
public interface UsuarioDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(UserEntity usuario);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(UserEntity usuario);

    @Query("SELECT * FROM usuarios WHERE email = :email LIMIT 1")
    UserEntity getByEmail(String email);

    @Query("SELECT * FROM usuarios WHERE pendiente_sincronizacion = 1")
    List<UserEntity> getPendientes();

    @Query("SELECT COUNT(*) FROM usuarios WHERE pendiente_sincronizacion = 1")
    int countPendientes();

    @Query("UPDATE usuarios SET pendiente_sincronizacion = 0 WHERE email = :email")
    void markSynced(String email);
}
