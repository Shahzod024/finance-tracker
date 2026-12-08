Мои финансы: полный актуальный код

Что внутри
  app/src/main/AndroidManifest.xml            манифест приложения
  app/src/main/java/com/example/expensetracker/   26 классов Java
  app/src/main/res/                             разметка экранов, рисунки, цвета, темы
  server/server.py                              сервер синхронизации (Python 3)

Как обновить проект
  1. Распаковать архив в папке Загрузки (появится папка ExpenseTracker_full).
  2. В Терминале выполнить:
     cp -R ~/Downloads/ExpenseTracker_full/app/src/main/. ~/AndroidStudioProjects/ExpenseTracker/app/src/main/
     cp ~/Downloads/ExpenseTracker_full/server/server.py ~/ExpenseTrackerServer/server.py
  3. Если остались файлы старых версий, удалить их:
     cd ~/AndroidStudioProjects/ExpenseTracker/app/src/main
     rm -f java/com/example/expensetracker/OperationAdapter.java java/com/example/expensetracker/PieChartView.java res/layout/item_expense.xml res/layout/spinner_item.xml res/layout/spinner_dropdown_item.xml
  4. Запустить сервер: cd ~/ExpenseTrackerServer && python3 server.py
  5. В Android Studio нажать Run.
