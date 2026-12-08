package ru.arena.speedo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.location.Location;

import java.util.ArrayList;
import java.util.List;

/** Trip statistics + track log storage. */
public final class Store extends SQLiteOpenHelper {
    private static final String NAME = "speedo.db";
    private static final int VERSION = 1;

    public Store(Context c) { super(c, NAME, null, VERSION); }

    public static final class Point {
        public long t;
        public double lat, lon;
        public float speed, acc;
        public Point(long t, double lat, double lon, float speed, float acc) {
            this.t = t; this.lat = lat; this.lon = lon; this.speed = speed; this.acc = acc;
        }
    }

    public static final class Session {
        public long id;
        public long start;
        public long end;
        public float km;
        public float maxSpeed;
        public float avgSpeed;
        public int source;
        public int points;
        public Session() {}
        public Session(long id, long start, long end, float km, float max, float avg, int src, int pts) {
            this.id = id; this.start = start; this.end = end; this.km = km;
            this.maxSpeed = max; this.avgSpeed = avg; this.source = src; this.points = pts;
        }
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE sessions(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "start INTEGER, end INTEGER, km REAL, max_speed REAL, avg_speed REAL," +
                "source INTEGER, points INTEGER)");
        db.execSQL("CREATE TABLE points(" +
                "sid INTEGER, t INTEGER, lat REAL, lon REAL, speed REAL, acc REAL)");
        db.execSQL("CREATE INDEX idx_points_sid ON points(sid)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) { }

    public long beginSession() {
        ContentValues v = new ContentValues();
        v.put("start", System.currentTimeMillis());
        v.put("end", 0L);
        v.put("km", 0f);
        v.put("max_speed", 0f);
        v.put("avg_speed", 0f);
        v.put("source", 0);
        v.put("points", 0);
        return getWritableDatabase().insert("sessions", null, v);
    }

    public void addPoint(long sid, Location last, float kmh, int source) {
        if (last == null) return;
        ContentValues v = new ContentValues();
        v.put("sid", sid);
        v.put("t", last.getTime());
        v.put("lat", last.getLatitude());
        v.put("lon", last.getLongitude());
        v.put("speed", kmh);
        v.put("acc", last.getAccuracy());
        getWritableDatabase().insert("points", null, v);
    }

    public void endSession(long sid, float km, float max, float avg, int source, long startedAt) {
        ContentValues v = new ContentValues();
        v.put("end", System.currentTimeMillis());
        v.put("km", km);
        v.put("max_speed", max);
        v.put("avg_speed", avg);
        v.put("source", source);
        getWritableDatabase().update("sessions", v, "id=?", new String[]{String.valueOf(sid)});
    }

    public void clearAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("points", null, null);
        db.delete("sessions", null, null);
    }

    public List<Session> sessions(int limit) {
        List<Session> out = new ArrayList<Session>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,start,end,km,max_speed,avg_speed,source,points FROM sessions " +
                "WHERE end>0 OR km>0 ORDER BY start DESC LIMIT " + limit, null);
        try {
            while (c.moveToNext()) {
                out.add(new Session(c.getLong(0), c.getLong(1), c.getLong(2),
                        c.getFloat(3), c.getFloat(4), c.getFloat(5), c.getInt(6), c.getInt(7)));
            }
        } finally { c.close(); }
        return out;
    }

    public List<Point> points(long sid) {
        List<Point> out = new ArrayList<Point>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT t,lat,lon,speed,acc FROM points WHERE sid=? ORDER BY t", new String[]{String.valueOf(sid)});
        try {
            while (c.moveToNext()) {
                out.add(new Point(c.getLong(0), c.getDouble(1), c.getDouble(2), c.getFloat(3), c.getFloat(4)));
            }
        } finally { c.close(); }
        return out;
    }
}
