package com.example.reloopoman;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;

public class AdminActivity extends AppCompatActivity {

    private EditText etMaterialId, etMaterialRate;
    private Spinner spinnerCategory;
    private Button btnInsert, btnUpdate, btnDelete, btnReset, btnReportView;
    private TextView tvReportOutput;
    private DatabaseReference materialsRef;
    private boolean isFieldsEnabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        etMaterialId = findViewById(R.id.etMaterialId);
        etMaterialRate = findViewById(R.id.etMaterialRate);
        spinnerCategory = findViewById(R.id.spinnerAdminCategory);
        btnInsert = findViewById(R.id.btnInsert);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);
        btnReset = findViewById(R.id.btnReset);
        btnReportView = findViewById(R.id.btnReportView);
        tvReportOutput = findViewById(R.id.tvAdminReportOutput);

        materialsRef = FirebaseDatabase.getInstance().getReference("Materials");

        // Populate Category Spinner
        String[] categories = {"Plastic", "Aluminum", "Paper & Cardboard", "Electronic Waste (E-Waste)", "Glass"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        spinnerCategory.setAdapter(adapter);
        spinnerCategory.setEnabled(false); // Disabled initially as required

        // UPDATE button enables fields for editing/inserting
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isFieldsEnabled) {
                    setFieldsState(true);
                    Toast.makeText(AdminActivity.this, "Fields enabled! Enter details and click INSERT or UPDATE.", Toast.LENGTH_SHORT).show();
                } else {
                    saveOrUpdateMaterial("Material Updated Successfully!");
                }
            }
        });

        // INSERT button
        btnInsert.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isFieldsEnabled) {
                    setFieldsState(true);
                    Toast.makeText(AdminActivity.this, "Fields enabled! Enter new material details and click INSERT again.", Toast.LENGTH_SHORT).show();
                } else {
                    saveOrUpdateMaterial("New Material Inserted Successfully!");
                }
            }
        });

        // DELETE button
        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String id = etMaterialId.getText().toString().trim();
                if (TextUtils.isEmpty(id)) {
                    etMaterialId.setEnabled(true);
                    etMaterialId.setError("Enter Material ID to delete");
                    etMaterialId.requestFocus();
                    return;
                }
                materialsRef.child(id).removeValue().addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(AdminActivity.this, "Material " + id + " Deleted!", Toast.LENGTH_SHORT).show();
                        resetForm();
                    } else {
                        Toast.makeText(AdminActivity.this, "Delete Failed!", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });

        // RESET button
        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetForm();
                Toast.makeText(AdminActivity.this, "Form Reset", Toast.LENGTH_SHORT).show();
            }
        });

        // REPORT VIEW button
        btnReportView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadReport();
            }
        });
    }

    private void setFieldsState(boolean enabled) {
        isFieldsEnabled = enabled;
        etMaterialId.setEnabled(enabled);
        etMaterialRate.setEnabled(enabled);
        spinnerCategory.setEnabled(enabled);
    }

    private void resetForm() {
        etMaterialId.setText("");
        etMaterialRate.setText("");
        spinnerCategory.setSelection(0);
        setFieldsState(false);
        tvReportOutput.setText("Click REPORT VIEW to load stored materials...");
    }

    private void saveOrUpdateMaterial(String successMsg) {
        String id = etMaterialId.getText().toString().trim();
        String rateStr = etMaterialRate.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();

        if (TextUtils.isEmpty(id)) {
            etMaterialId.setError("Material ID is required");
            return;
        }
        if (TextUtils.isEmpty(rateStr)) {
            etMaterialRate.setError("Rate per Kg is required");
            return;
        }

        double rate = Double.parseDouble(rateStr);

        HashMap<String, Object> matMap = new HashMap<>();
        matMap.put("materialId", id);
        matMap.put("category", category);
        matMap.put("ratePerKg", rate);

        materialsRef.child(id).setValue(matMap).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(AdminActivity.this, successMsg, Toast.LENGTH_SHORT).show();
                resetForm();
            } else {
                Toast.makeText(AdminActivity.this, "Operation Failed!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadReport() {
        materialsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    tvReportOutput.setText("No materials found in database.");
                    return;
                }
                StringBuilder sb = new StringBuilder("=== STORED MATERIALS REPORT ===\n\n");
                for (DataSnapshot item : snapshot.getChildren()) {
                    String id = item.child("materialId").getValue(String.class);
                    String cat = item.child("category").getValue(String.class);
                    Object rateObj = item.child("ratePerKg").getValue();
                    sb.append("ID: ").append(id)
                            .append(" | Category: ").append(cat)
                            .append(" | Rate: ").append(rateObj).append(" OMR/kg\n\n");
                }
                tvReportOutput.setText(sb.toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminActivity.this, "Error loading report: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}