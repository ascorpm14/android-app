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

public class ReportsActivity extends AppCompatActivity {

    private RecyclerView listView;
    private ReportAdapter adapter;
    private List<Report> reports = new ArrayList<>();
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        listView = findViewById(R.id.reportsList);
        listView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReportAdapter(reports);
        listView.setAdapter(adapter);

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        loadReports();
    }

    private void loadReports() {
        exec.execute(() -> {
            try {
                URL url = new URL("http://164.132.227.189:8090/api/reports");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(10000);
                StringBuilder r = new StringBuilder();
                Scanner s = new Scanner(c.getInputStream());
                while (s.hasNextLine()) r.append(s.nextLine());
                s.close();
                JSONObject json = new JSONObject(r.toString());
                JSONArray arr = json.getJSONArray("reports");
                List<Report> list = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject j = arr.getJSONObject(i);
                    list.add(new Report(
                        j.optString("job_id", "?"),
                        j.optString("last_run", "?"),
                        j.optString("last_status", "?")
                    ));
                }
                handler.post(() -> {
                    reports.clear();
                    reports.addAll(list);
                    adapter.notifyDataSetChanged();
                });
            } catch (Exception e) {
                handler.post(() -> {
                    reports.clear();
                    reports.add(new Report("Erreur", e.getMessage(), "error"));
                    adapter.notifyDataSetChanged();
                });
            }
        });
    }

    static class Report {
        final String jobId, lastRun, status;
        Report(String id, String lr, String s) { jobId = id; lastRun = lr; status = s; }
    }

    static class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.VH> {
        final List<Report> list;
        ReportAdapter(List<Report> l) { list = l; }
        @Override public VH onCreateViewHolder(ViewGroup p, int i) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_report, p, false));
        }
        @Override public void onBindViewHolder(VH h, int i) {
            Report r = list.get(i);
            h.jobId.setText("Job: " + r.jobId);
            h.lastRun.setText("Dernière exécution: " + r.lastRun.replace("T", " "));
            if ("ok".equals(r.status)) {
                h.status.setText("✓ SUCCÈS");
                h.status.setBackgroundColor(0xFF25D366);
            } else {
                h.status.setText("✗ ÉCHEC");
                h.status.setBackgroundColor(0xFFFF4444);
            }
        }
        @Override public int getItemCount() { return list.size(); }
        static class VH extends RecyclerView.ViewHolder {
            TextView jobId, status, lastRun;
            VH(View v) {
                super(v);
                jobId = v.findViewById(R.id.reportJobId);
                status = v.findViewById(R.id.reportStatus);
                lastRun = v.findViewById(R.id.reportLastRun);
            }
        }
    }
}
