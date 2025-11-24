package griffith;

// Buse Nur Shen - 3135928

import java.util.*;
import java.util.concurrent.Semaphore;

public class CollegeSimulation {

    static class Classroom {
        String name;
        int capacity;
        int studentsInside = 0;
        int visitorsInside = 0;
        boolean inSession = false;
        String currentLecturer = null;

        Semaphore lecturerGate = new Semaphore(1); // only 1 lecturer allowed
        Semaphore capacityGate;

        public Classroom(String n, int cap) {
            name = n;
            capacity = cap;
            capacityGate = new Semaphore(cap); // max people inside
        }
    }

    static class Student extends Thread {
        Classroom room;
        Random rand = new Random();

        public Student(Classroom r) {
            room = r;
        }

        public void run() {
            try {
                while (room.inSession) { // wait if lecturer is teaching
                    Thread.sleep(200);
                }

                room.capacityGate.acquire(); // wait if room full

                synchronized (room) {
                    room.studentsInside++; // safely enter classroom
                }

                Thread.sleep(rand.nextInt(2000) + 500); // stay inside

                while (room.inSession) { // cannot leave while lecture running
                    Thread.sleep(200);
                }

                synchronized (room) {
                    room.studentsInside--; // safely leave classroom
                }

                room.capacityGate.release(); // free space

            } catch (Exception e) {}
        }
    }

    static class Visitor extends Thread {
        Classroom room;
        Random rand = new Random();

        public Visitor(Classroom r) {
            room = r;
        }

        public void run() {
            try {
                while (room.inSession) { // wait if lecturer inside
                    Thread.sleep(200);
                }

                room.capacityGate.acquire(); // wait if room full
                synchronized (room) {
                    room.visitorsInside++; // safely enter
                }

                Thread.sleep(rand.nextInt(1500) + 500); // stay inside

                synchronized (room) {
                    room.visitorsInside--; // safely leave
                }

                room.capacityGate.release(); // free space

            } catch (Exception e) {}
        }
    }

    static class Lecturer extends Thread {
        String name;
        Classroom room;
        Random rand = new Random();

        public Lecturer(String n, Classroom r) {
            name = n;
            room = r;
        }

        public void run() {
            try {
                room.lecturerGate.acquire(); // only 1 lecturer can enter

                synchronized (room) {
                    room.currentLecturer = name;
                    room.inSession = true; // start lecture
                }

                Thread.sleep(rand.nextInt(3000) + 2000); // teaching time

                synchronized (room) {
                    room.currentLecturer = null;
                    room.inSession = false; // lecture finished
                }

                room.lecturerGate.release(); // leave room

            } catch (Exception e) {}
        }
    }

    static class Monitor extends Thread {
        List<Classroom> rooms;

        public Monitor(List<Classroom> list) {
            rooms = list;
        }

        public void run() {
            while (true) {
                System.out.println("\n==================================================================================");
                System.out.println("Classroom   Lecturer     InSession     Students     Visitors");
                System.out.println("==================================================================================");

                for (Classroom c : rooms) {
                    if (c.currentLecturer == null || !c.inSession) {
                        System.out.printf("%-10s  False\n", c.name); // no lecturer
                    } else {
                        System.out.printf("%-10s %-12s %-10s %-12d %-12d\n",
                                c.name,
                                c.currentLecturer,
                                c.inSession,
                                c.studentsInside,
                                c.visitorsInside
                        ); // show info
                    }
                }

                try {
                    Thread.sleep(2000); // update every 2 seconds
                } catch (InterruptedException e) {}
            }
        }
    }

    public static void main(String[] args) {
        Classroom w201 = new Classroom("W201", 60);
        Classroom w202 = new Classroom("W202", 60);
        Classroom w101 = new Classroom("W101", 20);
        Classroom js101 = new Classroom("JS101", 30);

        List<Classroom> rooms = Arrays.asList(w201, w202, w101, js101);

        String[] lecturers = {"Osama", "Barry", "Faheem", "Alex", "Aqeel", "Waseem"};
        Random rand = new Random();

        new Monitor(rooms).start(); // start monitor

        while (true) {
            Classroom c = rooms.get(rand.nextInt(rooms.size()));

            new Student(c).start(); // make a student

            if (c.visitorsInside < 5)
                new Visitor(c).start(); // make visitor

            if (rand.nextInt(10) > 7) {
                new Lecturer(lecturers[rand.nextInt(lecturers.length)], c).start(); // random lecture
            }

            try {
                Thread.sleep(500); // small delay before next activity
            } catch (InterruptedException e) {}
        }
    }
}
