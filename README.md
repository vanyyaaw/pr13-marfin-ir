# Практическая работа №13

Date Time API и проверка пересечения интервалов. Вариант 29.

## Запуск

- JDK 21. Windows: `run_selfcheck.bat`. Linux/macOS: `sh run_selfcheck.sh`.
- Ручной ввод CSV: `run_selfcheck.bat --interactive`.
- VS Code: Terminal → Run Task → №13 — SelfCheck.

## Индивидуальное задание

Буфер между интервалами увеличен с 0 до 20 минут. При меньшем промежутке book выбрасывает IllegalArgumentException с сообщением R3: room is not available.

public double addUtilization(String room, LocalDate date) — отбирает записи комнаты по дате начала, суммирует duration().toMinutes(), делит на 1440.0 и ограничивает результат 1.0; пустой список даёт 0.0.

## Проверки

24 модульных проверок + 15 строк CSV.

## Дополнительный вопрос №2

Допвопрос №2. Для комнаты R1 проверены интервалы 10:00–11:00 и 13:00–14:30. SelfCheck вызывает BookingService.overlaps и выводит false. Сравнение 13:00 < 11:00 ложно, а 10:00 < 14:30 истинно; конъюнкция даёт false. В Java оператор && при ложном первом условии сразу возвращает false.

## Материалы

- [DECISIONS.md](DECISIONS.md)
- [Activity](diagrams/activity.png)
- [Диаграмма классов](diagrams/class.png)
- Отчёт `REPORT.docx` хранится локально.
