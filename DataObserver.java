package com.example.expensetracker;

// Наблюдатель (паттерн Observer): экран реализует этот интерфейс
// и подписывается на репозиторий, чтобы узнавать об изменениях данных.
public interface DataObserver {

    void onDataChanged();
}
