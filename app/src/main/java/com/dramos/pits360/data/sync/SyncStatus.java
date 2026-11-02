package com.dramos.pits360.data.sync;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class SyncStatus {

    public enum State { SYNCING, SYNCED, ERROR, OFFLINE }

    private static volatile SyncStatus instance;

    private final MutableLiveData<State> state = new MutableLiveData<>(State.SYNCED);
    private final MutableLiveData<Integer> pendingCount = new MutableLiveData<>(0);

    private State current = State.SYNCED;

    private SyncStatus() {}

    public static SyncStatus getInstance() {
        if (instance == null) {
            synchronized (SyncStatus.class) {
                if (instance == null) {
                    instance = new SyncStatus();
                }
            }
        }
        return instance;
    }

    public LiveData<State> getState() {
        return state;
    }

    public LiveData<Integer> getPendingCount() {
        return pendingCount;
    }

    public State getCurrent() {
        return current;
    }

    public void setState(State newState) {
        this.current = newState;
        state.postValue(newState);
    }

    public void setPending(int count) {
        pendingCount.postValue(count);
    }
}
