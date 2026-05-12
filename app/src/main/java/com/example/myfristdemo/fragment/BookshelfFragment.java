package com.example.myfristdemo.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.myfristdemo.FavoritesActivity;
import com.example.myfristdemo.R;
import com.example.myfristdemo.SubjectActivity;
import com.example.myfristdemo.data.PoemRepository;
import com.example.myfristdemo.model.Poem;

import java.util.List;

/**
 * 书架 Tab - 展示诗词列表
 */
public class BookshelfFragment extends Fragment {

    private String username;

    private static final int[] ITEM_IDS = {
            R.id.item_jiangjinjiu,
            R.id.item_lisao,
            R.id.item_niaomingjian,
            R.id.item_denggao,
            R.id.item_yijianmei,
            R.id.item_yinjiu
    };

    private static final int[] IMAGE_VIEW_IDS = {
            R.id.img_jiangjinjiu,
            R.id.img_lisao,
            R.id.img_niaomingjian,
            R.id.img_denggao,
            R.id.img_yijianmei,
            R.id.img_yinjiu
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_bookshelf, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 接收用户信息（从主Activity传递）
        if (getArguments() != null) {
            username = getArguments().getString("username");
        }

        // 设置欢迎语
        TextView tvWelcome = view.findViewById(R.id.tvWelcome);
        if (username != null && !username.isEmpty()) {
            tvWelcome.setText("尊敬的用户" + username + ",欢迎来到诗词大全");
        }

        // 返回按钮（退出登录）
        view.findViewById(R.id.button1).setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().finish();
            }
        });

        // 加载诗词列表
        loadPoemsFromDatabase();

        // 我的收藏入口
        view.findViewById(R.id.item_favorites).setOnClickListener(v -> {
            if (getContext() != null) {
                Intent intent = new Intent(getContext(), FavoritesActivity.class);
                startActivity(intent);
            }
        });
    }

    /**
     * 从 Room 数据库加载所有诗词，填充到卡片列表中
     */
    private void loadPoemsFromDatabase() {
        if (getContext() == null) return;
        PoemRepository repository = new PoemRepository(getContext());
        List<Poem> poems = repository.getAllPoems();

        if (poems == null || poems.isEmpty()) return;

        for (int i = 0; i < poems.size() && i < IMAGE_VIEW_IDS.length; i++) {
            Poem poem = poems.get(i);

            ImageView imageView = getView().findViewById(IMAGE_VIEW_IDS[i]);
            if (imageView != null) {
                int coverResId = getCoverResourceId(poem.getCoverResName());
                Glide.with(this)
                        .load(coverResId)
                        .placeholder(R.drawable.book_chinese_placeholder)
                        .error(R.drawable.book_chinese_placeholder)
                        .override(240, 300)
                        .centerCrop()
                        .into(imageView);
            }

            getView().findViewById(ITEM_IDS[i]).setOnClickListener(
                    v -> openSubject(poem.getTitle())
            );
        }
    }

    private void openSubject(String title) {
        if (getContext() == null) return;
        Intent intent = new Intent(getContext(), SubjectActivity.class);
        intent.putExtra("subject_name", title);
        startActivity(intent);
    }

    private int getCoverResourceId(String resName) {
        if (resName == null || resName.isEmpty()) return R.drawable.book_chinese_placeholder;
        try {
            return getResources().getIdentifier(resName, "drawable", getContext().getPackageName());
        } catch (Exception e) {
            return R.drawable.book_chinese_placeholder;
        }
    }
}
