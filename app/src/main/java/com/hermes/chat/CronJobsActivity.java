package com.hermes.chat;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CronJobsActivity extends AppCompatActivity {

    private RecyclerView listView;
    private CronAdapter adapter;
    private List<CronJob> jobs = new ArrayList<>();
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cron_jobs);

        listView = findViewById(R.id.cronList);
        listView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CronAdapter(jobs);
        listView.setAdapter(adapter);

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        loadJobs();
    }

    private void loadJobs() {
        exec.execute(() -> {
            try {
                URL url = new URL("http://164.132.227.189:8090/api/cron-jobs");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(10000);
                StringBuilder r = new StringBuilder();
                Scanner s = new Scanner(c.getInputStream());
                while (s.hasNextLine()) r.append(s.nextLine());
                s.close();
                JSONObject json = new JSONObject(r.toString());
                JSONArray arr = json.getJSONArray("jobs");
                List<CronJob> list = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject j = arr.getJSONObject(i);
                    list.add(new CronJob(
                        j.optString("name", j.optString("id", "?")),
                        j.optString("status", "?"),
                        j.optString("schedule", "?"),
                        j.optString("next_run", "?"),
                        j.optString("last_run", "?"),
                        j.optString("script", "")
                    ));
                }
                handler.post(() -> {
                    jobs.clear();
                    jobs.addAll(list);
                    adapter.notifyDataSetChanged();
                });
            } catch (Exception e) {
                handler.post(() -> {
                    jobs.clear();
                    jobs.add(new CronJob("Erreur", "error", e.getMessage(), "", "", ""));
                    adapter.notifyDataSetChanged();
                });
            }
        });
    }

    static class CronJob {
        final String name, status, schedule, nextRun, lastRun, script;
        CronJob(String n, String s, String sch, String nr, String lr, String sc) {
            name = n; status = s; schedule = sch; nextRun = nr; lastRun = lr; script = sc;
        }
    }

    static class CronAdapter extends RecyclerView.Adapter<CronAdapter.VH> {
        final List<CronJob> list;
        CronAdapter(List<CronJob> l) { list = l; }
        @Override public VH onCreateViewHolder(ViewGroup p, int i) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_cron_job, p, false));
        }
        @Override public void onBindViewHolder(VH h, int i) {
            CronJob j = list.get(i);
            h.name.setText(j.name);
            h.schedule.setText("⏰ " + j.schedule);
            h.nextRun.setText("Prochain: " + j.nextRun.replace("T", " ").substring(0, Math.min(19, j.nextRun.length())));
            h.lastRun.setText("Dernier: " + j.lastRun);
            if ("active".equals(j.status)) {
                h.status.setText("● ACTIF");
                h.status.setBackgroundColor(0xFF25D366);
            } else {
                h.status.setText("○ INACTIF");
                h.status.setBackgroundColor(0xFF8696A0);
            }
        }
        @Override public int getItemCount() { return list.size(); }
        static class VH extends RecyclerView.ViewHolder {
            TextView name, status, schedule, nextRun, lastRun;
            VH(View v) {
                super(v);
                name = v.findViewById(R.id.jobName);
                status = v.findViewById(R.id.jobStatus);
                schedule = v.findViewById(R.id.jobSchedule);
                nextRun = v.findViewById(R.id.jobNextRun);
                lastRun = v.findViewById(R.id.jobLastRun);
            }
        }
    }
}
