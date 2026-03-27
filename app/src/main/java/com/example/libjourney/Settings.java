package com.example.libjourney;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.libjourney.databinding.FragmentSettingsBinding;
import com.example.libjourney.model.AppSettings;
import com.example.libjourney.viewmodel.SharedViewModel;

public class Settings extends Fragment {

    private FragmentSettingsBinding binding;
    private SharedViewModel viewModel;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {

        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();

    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);

        setupSettings();
    }

    private void setupSettings() {
        AppSettings settings = viewModel.getSettings().getValue();
        if (settings == null) {
            settings = new AppSettings();
        }

        RadioGroup rgTheme = binding.rgTheme;
        if (settings.isDarkMode()) {
            rgTheme.check(R.id.rbDark);
        } else {
            rgTheme.check(R.id.rbLight);
        }

        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isDark = checkedId == R.id.rbDark;
            viewModel.updateDarkMode(isDark);
        });

        SeekBar sbFontSize = binding.sbFontSize;
        TextView tvFontSizeValue = binding.tvFontSizeValue;
        sbFontSize.setProgress(settings.getFontSize());
        tvFontSizeValue.setText(settings.getFontSize() + "sp");

        sbFontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    int fontSize = Math.max(12, progress);
                    tvFontSizeValue.setText(fontSize + "sp");
                    viewModel.updateFontSize(fontSize);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        SeekBar sbLineSpacing = binding.sbLineSpacing;
        TextView tvLineSpacingValue = binding.tvLineSpacingValue;
        int lineSpacingProgress = (int) (settings.getLineSpacing() * 10);
        sbLineSpacing.setProgress(lineSpacingProgress);
        tvLineSpacingValue.setText(String.valueOf(settings.getLineSpacing()));

        sbLineSpacing.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    float lineSpacing = progress / 10.0f;
                    tvLineSpacingValue.setText(String.valueOf(lineSpacing));
                    viewModel.updateLineSpacing(lineSpacing);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        RadioGroup rgTextAlignment = binding.rgTextAlignment;
        int alignmentId = getAlignmentRadioButtonId(settings.getTextAlignment());
        rgTextAlignment.check(alignmentId);

        rgTextAlignment.setOnCheckedChangeListener((group, checkedId) -> {
            int alignment = getAlignmentFromRadioButtonId(checkedId);
            viewModel.updateTextAlignment(alignment);
        });
    }

    private int getAlignmentRadioButtonId(int alignment) {
        switch (alignment) {
            case AppSettings.TEXT_ALIGN_CENTER:
                return R.id.rbAlignCenter;
            case AppSettings.TEXT_ALIGN_JUSTIFY:
                return R.id.rbAlignJustify;
            default:
                return R.id.rbAlignLeft;
        }
    }

    private int getAlignmentFromRadioButtonId(int radioButtonId) {
        if (radioButtonId == R.id.rbAlignCenter) {
            return AppSettings.TEXT_ALIGN_CENTER;
        } else if (radioButtonId == R.id.rbAlignJustify) {
            return AppSettings.TEXT_ALIGN_JUSTIFY;
        } else {
            return AppSettings.TEXT_ALIGN_LEFT;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

}
