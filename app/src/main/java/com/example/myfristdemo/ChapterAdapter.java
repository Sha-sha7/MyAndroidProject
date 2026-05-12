package com.example.myfristdemo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.myfristdemo.R;
import com.example.myfristdemo.api.model.NovelDetailData;

import java.util.List;

/**
 * 章节列表适配器（使用API返回的ChapterSummary数据）
 */
public class ChapterAdapter extends BaseAdapter {

    private Context context;
    private List<NovelDetailData.ChapterSummary> chapters;
    private int novelId;

    public ChapterAdapter(Context context, List<NovelDetailData.ChapterSummary> chapters, int novelId) {
        this.context = context;
        this.chapters = chapters;
        this.novelId = novelId;
    }

    @Override
    public int getCount() { return chapters.size(); }

    @Override
    public Object getItem(int position) { return chapters.get(position); }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_chapter, parent, false);
            holder = new ViewHolder();
            holder.tvOrder = convertView.findViewById(R.id.tvChapterOrder);
            holder.tvTitle = convertView.findViewById(R.id.tvChapterTitle);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        NovelDetailData.ChapterSummary chapter = chapters.get(position);
        holder.tvOrder.setText(String.valueOf(chapter.getChapter_order()));
        holder.tvTitle.setText(chapter.getTitle());

        return convertView;
    }

    static class ViewHolder {
        TextView tvOrder;
        TextView tvTitle;
    }
}
