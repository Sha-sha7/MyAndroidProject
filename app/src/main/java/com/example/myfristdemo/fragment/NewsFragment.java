package com.example.myfristdemo.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.myfristdemo.R;

/**
 * 资讯 Tab - 占位页面（后续填充内容）
 */
public class NewsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_placeholder, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        TextView tvTitle = view.findViewById(R.id.tvPlaceholderTitle);
        tvTitle.setText("📰 资讯");
        
        tvTitle = view.findViewById(R.id.tvPlaceholderDesc);
        tvTitle.setText("古诗词相关资讯正在筹备中...");
    }
}
