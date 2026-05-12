package com.example.myfristdemo.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Timer;
import java.util.TimerTask;

public class SplashViewModel extends ViewModel {
    private MutableLiveData<Integer> remainingTime = new MutableLiveData<>();
    private MutableLiveData<Boolean> shouldNavigateToLogin = new MutableLiveData<>();
    private Timer timer;
    private int countDown = 3;

    public SplashViewModel() {
        remainingTime.setValue(countDown);
    }

    public void startCountdown() {
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                countDown--;
                if (countDown >= 0) {
                    remainingTime.postValue(countDown);
                } else {
                    shouldNavigateToLogin.postValue(true);
                    stopTimer();
                }
            }
        }, 1000, 1000);
    }

    public void skipCountdown() {
        shouldNavigateToLogin.postValue(true);
        stopTimer();
    }

    public LiveData<Integer> getRemainingTime() {
        return remainingTime;
    }

    public LiveData<Boolean> getShouldNavigateToLogin() {
        return shouldNavigateToLogin;
    }

    private void stopTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        stopTimer();
    }
}