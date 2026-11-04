package com.dramos.pits360.data;

public interface Callback<T> {
    void onSuccess(T result);
    void onError(String message);
}
