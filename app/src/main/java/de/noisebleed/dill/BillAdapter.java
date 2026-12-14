package de.noisebleed.dill;

import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class BillAdapter extends RecyclerView.Adapter<BillAdapter.Holder> {

    public interface OnBillClickListener {
        void onBillClick(Bill bill);

        /** Langer Tipp: startet bzw. erweitert die Mehrfachauswahl. */
        void onBillLongClick(Bill bill);
    }

    private final List<Bill> bills = new ArrayList<>();
    /** IDs der ausgewählten Rechnungen, in Auswahlreihenfolge. Überlebt setBills(). */
    private final Set<String> selected = new LinkedHashSet<>();
    private final OnBillClickListener listener;

    public BillAdapter(OnBillClickListener listener) {
        this.listener = listener;
    }

    public void setBills(List<Bill> newBills) {
        bills.clear();
        bills.addAll(newBills);
        // Die Liste ist klein, ein komplettes Neuzeichnen ist billiger als DiffUtil-Pflege.
        // Gelöschte Rechnungen aus der Auswahl werfen.
        Set<String> ids = new LinkedHashSet<>();
        for (Bill b : bills) {
            ids.add(b.id);
        }
        selected.retainAll(ids);
        notifyDataSetChanged();
    }

    public boolean isSelecting() {
        return !selected.isEmpty();
    }

    public void toggleSelection(Bill bill) {
        if (!selected.remove(bill.id)) {
            selected.add(bill.id);
        }
        notifyItemChanged(bills.indexOf(bill));
    }

    public void selectAll() {
        for (Bill b : bills) {
            selected.add(b.id);
        }
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selected.clear();
        notifyDataSetChanged();
    }

    public int selectedCount() {
        return selected.size();
    }

    /** Die ausgewählten Rechnungen in Listenreihenfolge. */
    public List<Bill> selectedBills() {
        List<Bill> result = new ArrayList<>();
        for (Bill b : bills) {
            if (selected.contains(b.id)) {
                result.add(b);
            }
        }
        return result;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bill, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Bill bill = bills.get(position);
        holder.bind(bill, listener, selected.contains(bill.id));
    }

    @Override
    public int getItemCount() {
        return bills.size();
    }

    static class Holder extends RecyclerView.ViewHolder {

        private final TextView doctor;
        private final TextView details;
        private final TextView status;

        Holder(View itemView) {
            super(itemView);
            doctor = itemView.findViewById(R.id.bill_doctor);
            details = itemView.findViewById(R.id.bill_details);
            status = itemView.findViewById(R.id.bill_status);
        }

        void bind(Bill bill, OnBillClickListener listener, boolean isSelected) {
            var context = itemView.getContext();
            doctor.setText(bill.doctor.isEmpty() ? context.getString(R.string.unknown_doctor) : bill.doctor);

            String date = bill.displayBillingDate();
            String amount = bill.displayAmount();
            StringBuilder line = new StringBuilder();
            line.append(date != null ? date : context.getString(R.string.unknown_date));
            line.append("  ·  ");
            line.append(amount != null ? amount : context.getString(R.string.unknown_amount));
            details.setText(line);

            StringBuilder state = new StringBuilder();
            state.append(context.getString(bill.exported ? R.string.status_exported : R.string.status_new));
            if (bill.paid) {
                state.append("  ·  ").append(context.getString(R.string.status_paid));
            }
            if (bill.sentHuk) {
                state.append("  ·  ").append(context.getString(R.string.status_huk));
            }
            if (bill.sentBeihilfe) {
                state.append("  ·  ").append(context.getString(R.string.status_beihilfe));
            }
            status.setText(state);
            status.setTextColor(ContextCompat.getColor(context,
                    bill.exported ? R.color.status_done : R.color.status_new));

            // Ausgewählte Zeilen bekommen die Container-Farbe des Themes, in Hell und Dunkel passend.
            if (isSelected) {
                itemView.setBackgroundColor(MaterialColors.getColor(itemView,
                        com.google.android.material.R.attr.colorSecondaryContainer));
            } else {
                itemView.setBackgroundResource(selectableBackground(itemView));
            }

            itemView.setOnClickListener(v -> listener.onBillClick(bill));
            itemView.setOnLongClickListener(v -> {
                listener.onBillLongClick(bill);
                return true;
            });
        }

        private static int selectableBackground(View view) {
            TypedValue value = new TypedValue();
            view.getContext().getTheme().resolveAttribute(
                    android.R.attr.selectableItemBackground, value, true);
            return value.resourceId;
        }
    }
}
