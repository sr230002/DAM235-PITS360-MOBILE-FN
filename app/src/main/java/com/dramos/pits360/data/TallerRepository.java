package com.dramos.pits360.data;

import com.dramos.pits360.model.Taller;
import java.util.List;

public interface TallerRepository {
    void getTalleres(Callback<List<Taller>> callback);

    /** Snapshot de Room sin red: pintado inmediato. Vacio = no hay cache. */
    void getTalleresDeCache(Callback<List<Taller>> callback);
}
