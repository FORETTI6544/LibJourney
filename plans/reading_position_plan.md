# План реализации: Сохранение позиции чтения и последней открытой книги

## Требования

1. **Сохранение номера страницы**: для каждой книги в SP сохраняется номер страницы, на которой остановилось чтение
2. **Восстановление позиции**: при открытии книги открывается сохранённая страница
3. **Продолжить чтение**: кнопка открывает последнюю открытую книгу (по времени) с сохранённой страницы

## Текущая архитектура

```
┌─────────────────────────────────────────────────────────────────┐
│                        SharedViewModel                          │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────────┐  │
│  │ library     │  │ currentBook │  │ SharedPreferences      │  │
│  │ LiveData    │  │ LiveData    │  │ (JSON: key=library)    │  │
│  └─────────────┘  └─────────────┘  └─────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

## Изменения в архитектуре

```
┌─────────────────────────────────────────────────────────────────┐
│                        SharedViewModel                          │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────────┐  │
│  │ library     │  │ currentBook │  │ SharedPreferences      │  │
│  │ LiveData    │  │ LiveData    │  │ ┌─────────────────────┐│  │
│  └─────────────┘  └─────────────┘  │ │ KEY_LIBRARY (JSON)  ││  │
│                                    │ │ - filePath          ││  │
│  ┌─────────────────────────────┐  │ │ - currentPage       ││  │
│  │ KEY_LAST_OPENED_BOOK_ID     │  │ │ - lastOpened         ││  │
│  │ (String)                    │  │ └─────────────────────┘│  │
│  └─────────────────────────────┘  │ │ KEY_LAST_OPENED_BOOK ││  │
│                                    │ │ (String: filePath)   ││  │
│                                    └─────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

## Список изменений

### 1. Модель Book (Book.java)
- Поле `currentPage` (int) - номер страницы для каждой книги
- Геттер/сеттер для currentPage

### 2. SharedViewModel (SharedViewModel.java)
- Добавить константу `KEY_LAST_OPENED_BOOK = "last_opened_book"`
- Модифицировать `saveBooksToStorage()` для сохранения `currentPage` в JSON
- Модифицировать `loadBooksFromStorage()` для загрузки `currentPage`
- Метод `saveLastOpenedBook(String filePath)` - сохраняет filePath последней открытой книги
- Метод `getLastOpenedBook()` - возвращает последнюю открытую книгу или null
- Метод `updateBookPage(String filePath, int page)` - обновляет страницу для книги в библиотеке

### 3. ReadingBookFragment (ReadingBookFragment.java)
- В методе `updatePage()` - вызов `viewModel.updateBookPage()` для сохранения страницы
- При открытии книги - восстановление текущей страницы из книги (book.getCurrentPage())

### 4. Catalog (Catalog.java)
- Обновить обработчик `continueBtn`:
  - Получить последнюю открытую книгу через `viewModel.getLastOpenedBook()`
  - Установить как `currentBook`
  - Перейти к ReadingBookFragment

## Поток данных

### Сохранение позиции чтения
```
ReadingBookFragment.updatePage()
    → viewModel.updateBookPage(filePath, currentPage)
    → SharedViewModel.findBookInLibrary(filePath)
    → book.setCurrentPage(currentPage)
    → saveBooksToStorage() → JSON
```

### Восстановление позиции
```
ReadingBookFragment.onViewCreated()
    → viewModel.getCurrentBook().observe()
    → displayBook(book)
    → loadBookText()
    → currentPage = book.getCurrentPage() (по умолчанию 1)
    → updatePage()
```

### Продолжить чтение
```
Catalog.continueBtn.onClick()
    → viewModel.getLastOpenedBook()
    → viewModel.setCurrentBook(book)
    → navigate(R.id.ReadingBookFragment)