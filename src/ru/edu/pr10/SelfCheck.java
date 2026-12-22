package ru.edu.pr10;

import java.time.*;
import java.nio.file.*;
import java.util.*;

public class SelfCheck {
    private static final LocalDate DATE = LocalDate.of(2026, 10, 1);
    private static final LocalDateTime NOW = DATE.atStartOfDay();
    private static int passed, failed;
    private static LocalDateTime at(int hour, int minute) { return DATE.atTime(hour, minute); }
    private static void require(boolean value) { if (!value) throw new AssertionError("Unexpected result"); }
    private static void test(String title, Runnable action) {
        try { action.run(); passed++; System.out.println("PASS " + title); }
        catch (RuntimeException | AssertionError ex) { failed++; System.out.println("FAIL " + title + " - " + ex); }
    }
    private static void rejects(String rule, Runnable action) {
        try { action.run(); } catch (IllegalArgumentException ex) { require(ex.getMessage().startsWith(rule + ":")); return; }
        throw new AssertionError("Expected " + rule);
    }
    private static Booking book(BookingService s, LocalDateTime start, LocalDateTime end) {
        return s.book("B", "R1", start, end, NOW);
    }
    private static BookingService fresh() { return new BookingService(new BookingRepository()); }
    private static void unit() {
        Booking b = new Booking("B1", "R1", at(10,0), at(11,0));
        BookingRepository repo = new BookingRepository();
        BookingService s = new BookingService(repo);
        test("01 record duration", () -> require(b.duration().toMinutes() == 60));
        test("02 record accessors", () -> require(b.id().equals("B1") && b.roomId().equals("R1") && b.start().equals(at(10,0)) && b.end().equals(at(11,0))));
        test("03 overlaps - defense 2", () -> { boolean result=s.overlaps(b,at(13,0),at(14,30)); System.out.println("10:00-11:00 / 13:00-14:30 -> " + result); require(!result); });
        test("04 partial overlap", () -> require(s.overlaps(b,at(10,30),at(11,30))));
        test("05 touching geometry", () -> require(!s.overlaps(b,at(11,0),at(12,0))));
        test("06 nested", () -> require(s.overlaps(b,at(10,10),at(10,30))));
        test("07 available", () -> require(s.isAvailable("R1",at(10,0),at(11,0))));
        repo.save(b);
        test("08 unavailable", () -> require(!s.isAvailable("R1",at(10,30),at(11,30))));
        test("09 availability is read-only", () -> { int before=repo.findByRoom("R1").size(); s.isAvailable("R1",at(13,0),at(14,0)); require(before==repo.findByRoom("R1").size()); });
        test("10 successful booking saved", () -> { Booking created=book(s,at(13,0),at(14,0)); require(repo.findByRoom("R1").contains(created)); });
        test("11 invalid order", () -> { rejects("R1",()->book(s,at(14,0),at(14,0))); rejects("R1",()->book(s,at(14,0),at(13,0))); });
        test("12 14 minutes", () -> rejects("R2",()->book(s,at(15,0),at(15,14))));
        test("13 9 hours", () -> rejects("R2",()->book(s,at(15,0),at(15,0).plusHours(9))));
        test("14 15 minutes", () -> require(book(fresh(),at(15,0),at(15,15)).duration().toMinutes()==15));
        test("15 8 hours across midnight", () -> require(book(fresh(),at(16,0),at(16,0).plusHours(8)).duration().toMinutes()==480));
        test("16 past", () -> rejects("R5",()->book(s,NOW.minusHours(1),NOW)));
        test("17 conflict", () -> rejects("R3",()->book(s,at(10,30),at(11,30))));
        test("18 touching rejected by variant 29", () -> rejects("R3",()->book(s,at(11,0),at(12,0))));
        test("A1 buffer 15 rejected", () -> rejects("R3",()->book(s,at(11,15),at(12,0))));
        test("A2 buffer 20 accepted", () -> require(book(s,at(11,20),at(12,0))!=null));
        test("A3 reverse gap", () -> { require(!s.isAvailable("R1",at(9,0),at(9,41))); require(s.isAvailable("R1",at(9,0),at(9,40))); });
        test("B1 utilization", () -> require(Math.abs(s.addUtilization("R1",DATE)-160/1440.0)<1e-9));
        test("B2 empty utilization", () -> require(s.addUtilization("R2",DATE)==0));
        test("B3 capped utilization", () -> { BookingRepository r=new BookingRepository(); r.save(new Booking("X","R1",NOW,NOW.plusHours(30))); require(new BookingService(r).addUtilization("R1",DATE)==1); });
    }
    private static void csv(Path path) throws Exception {
        BookingService s=fresh(); int number=0;
        for (String line : Files.readAllLines(path)) {
            if (line.isBlank() || line.startsWith("#") || line.startsWith("room;")) continue;
            String[] f=line.split(";",-1); final int row=++number;
            test("CSV " + row, () -> {
                require(f.length==4);
                String actual;
                try { s.book("CSV"+row,f[0],LocalDateTime.parse(f[1]),LocalDateTime.parse(f[2]),NOW); actual="OK"; }
                catch (IllegalArgumentException ex) { actual="FAIL " + ex.getMessage().split(":")[0]; }
                System.out.println("  " + f[0] + " " + f[1] + " / " + f[2] + " -> " + actual);
                require(actual.equals(f[3]));
            });
        }
    }
    public static void main(String[] args) throws Exception {
        unit(); String path="data/sample.csv";
        if (args.length>0 && args[0].equals("--interactive")) { System.out.print("CSV path: "); String input=new Scanner(System.in).nextLine().trim(); if(!input.isEmpty()) path=input; }
        csv(Path.of(path)); System.out.printf("PASS=%d FAIL=%d%n",passed,failed); if(failed>0) System.exit(1);
    }
}
