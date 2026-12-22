package ru.edu.pr10;

import java.time.*;
import java.nio.file.*;
import java.util.*;

public class SelfCheck {
    private static final LocalDate DATE = LocalDate.of(2026, 10, 1);
    private static final LocalDateTime NOW = DATE.atStartOfDay();
    private static int passed, failed;
    private static LocalDateTime at(int hour, int minute) { return DATE.atTime(hour, minute); }
    private static void require(boolean value) { if (!value) throw new AssertionError("Неожиданный результат"); }
    private static void test(String title, Runnable action) {
        try { action.run(); passed++; System.out.println("PASS — пройден: " + title); }
        catch (RuntimeException | AssertionError ex) { failed++; System.out.println("FAIL — ошибка: " + title + " - " + ex); }
    }
    private static void rejects(String rule, Runnable action) {
        try { action.run(); } catch (IllegalArgumentException ex) { require(ex.getMessage().startsWith(rule + ":")); return; }
        throw new AssertionError("Ожидалось исключение для правила " + rule);
    }
    private static Booking book(BookingService s, LocalDateTime start, LocalDateTime end) {
        return s.book("B", "R1", start, end, NOW);
    }
    private static BookingService fresh() { return new BookingService(new BookingRepository()); }
    private static void unit() {
        Booking b = new Booking("B1", "R1", at(10,0), at(11,0));
        BookingRepository repo = new BookingRepository();
        BookingService s = new BookingService(repo);
        test("01 Длительность бронирования", () -> require(b.duration().toMinutes() == 60));
        test("02 Получение полей бронирования", () -> require(b.id().equals("B1") && b.roomId().equals("R1") && b.start().equals(at(10,0)) && b.end().equals(at(11,0))));
        test("03 Интервалы не пересекаются (допвопрос №2)", () -> {
            LocalDateTime start = at(13, 0);
            LocalDateTime end = at(14, 30);
            boolean result = s.overlaps(b, start, end);
            System.out.println("  R1: 10:00–11:00 и 13:00–14:30 -> " + result);
            // 13:00 < 11:00 = false, 10:00 < 14:30 = true.
            // Для пересечения оба условия должны быть истинными.
            require(!result);
        });
        test("04 Частичное пересечение интервалов", () -> require(s.overlaps(b,at(10,30),at(11,30))));
        test("05 Касание границ интервалов", () -> require(!s.overlaps(b,at(11,0),at(12,0))));
        test("06 Один интервал внутри другого", () -> require(s.overlaps(b,at(10,10),at(10,30))));
        test("07 Комната свободна", () -> require(s.isAvailable("R1",at(10,0),at(11,0))));
        repo.save(b);
        test("08 Комната занята", () -> require(!s.isAvailable("R1",at(10,30),at(11,30))));
        test("09 Проверка доступности без изменения данных", () -> { int before=repo.findByRoom("R1").size(); s.isAvailable("R1",at(13,0),at(14,0)); require(before==repo.findByRoom("R1").size()); });
        test("10 Бронирование успешно сохранено", () -> { Booking created=book(s,at(13,0),at(14,0)); require(repo.findByRoom("R1").contains(created)); });
        test("11 Неверный порядок дат и времени (R1)", () -> { rejects("R1",()->book(s,at(14,0),at(14,0))); rejects("R1",()->book(s,at(14,0),at(13,0))); });
        test("12 Бронирование на 14 минут отклонено (R2)", () -> rejects("R2",()->book(s,at(15,0),at(15,14))));
        test("13 Бронирование на 9 часов отклонено (R2)", () -> rejects("R2",()->book(s,at(15,0),at(15,0).plusHours(9))));
        test("14 Минимальная длительность 15 минут", () -> require(book(fresh(),at(15,0),at(15,15)).duration().toMinutes()==15));
        test("15 Максимальная длительность 8 часов через полночь", () -> require(book(fresh(),at(16,0),at(16,0).plusHours(8)).duration().toMinutes()==480));
        test("16 Бронирование в прошлом (R5)", () -> rejects("R5",()->book(s,NOW.minusHours(1),NOW)));
        test("17 Конфликт бронирований (R3)", () -> rejects("R3",()->book(s,at(10,30),at(11,30))));
        test("18 Касание отклонено по варианту 29", () -> rejects("R3",()->book(s,at(11,0),at(12,0))));
        test("A1 Пауза 15 минут — отказ", () -> rejects("R3",()->book(s,at(11,15),at(12,0))));
        test("A2 Пауза 20 минут — разрешено", () -> require(book(s,at(11,20),at(12,0))!=null));
        test("A3 Проверка паузы перед бронированием", () -> { require(!s.isAvailable("R1",at(9,0),at(9,41))); require(s.isAvailable("R1",at(9,0),at(9,40))); });
        test("B1 Расчёт загрузки комнаты", () -> require(Math.abs(s.addUtilization("R1",DATE)-160/1440.0)<1e-9));
        test("B2 Загрузка свободной комнаты", () -> require(s.addUtilization("R2",DATE)==0));
        test("B3 Ограничение загрузки до 100%", () -> { BookingRepository r=new BookingRepository(); r.save(new Booking("X","R1",NOW,NOW.plusHours(30))); require(new BookingService(r).addUtilization("R1",DATE)==1); });
    }
    private static void csv(Path path) throws Exception {
        BookingService s=fresh(); int number=0;
        for (String line : Files.readAllLines(path)) {
            if (line.isBlank() || line.startsWith("#") || line.startsWith("room;")) continue;
            String[] f=line.split(";",-1); final int row=++number;
            test("Строка CSV №" + row, () -> {
                require(f.length==4);
                String actual;
                try { s.book("CSV"+row,f[0],LocalDateTime.parse(f[1]),LocalDateTime.parse(f[2]),NOW); actual="OK"; }
                catch (IllegalArgumentException ex) { actual="FAIL " + ex.getMessage().split(":")[0]; }
                System.out.println("  Комната " + f[0] + ", " + f[1] + " — " + f[2] + " -> " +
                        (actual.equals("OK") ? "бронирование создано" : "бронь отклонена (" + actual.substring(5) + ")"));
                require(actual.equals(f[3]));
            });
        }
    }
    public static void main(String[] args) throws Exception {
        unit(); String path="data/sample.csv";
        if (args.length>0 && args[0].equals("--interactive")) { System.out.print("Введите путь к CSV-файлу: "); String input=new Scanner(System.in).nextLine().trim(); if(!input.isEmpty()) path=input; }
        csv(Path.of(path)); System.out.printf("Итог: PASS=%d (пройдено), FAIL=%d (ошибок)%n",passed,failed); if(failed>0) System.exit(1);
    }
}
