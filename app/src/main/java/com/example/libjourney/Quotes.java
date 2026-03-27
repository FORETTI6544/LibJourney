package com.example.libjourney;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libjourney.adapter.QuoteAdapter;
import com.example.libjourney.databinding.FragmentQuotesBinding;
import com.example.libjourney.model.Quote;
import com.example.libjourney.viewmodel.SharedViewModel;

import java.util.List;

public class Quotes extends Fragment {

    private FragmentQuotesBinding binding;
    private SharedViewModel viewModel;
    private QuoteAdapter adapter;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {

        binding = FragmentQuotesBinding.inflate(inflater, container, false);
        return binding.getRoot();

    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        setupRecyclerView();

        viewModel.getQuotes().observe(getViewLifecycleOwner(), quotes -> {
            updateQuotesList(quotes);
        });
    }

    private void setupRecyclerView() {
        adapter = new QuoteAdapter();
        binding.rvQuotes.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvQuotes.setAdapter(adapter);

        adapter.setOnRemoveClickListener(quote -> {
            viewModel.removeQuote(quote);
        });
    }

    private void updateQuotesList(List<Quote> quotes) {
        adapter.setQuotes(quotes);
        
        if (quotes == null || quotes.isEmpty()) {
            binding.rvQuotes.setVisibility(View.GONE);
            binding.tvEmptyQuotes.setVisibility(View.VISIBLE);
        } else {
            adapter.setQuotes(quotes);
            binding.rvQuotes.setAdapter(adapter);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
