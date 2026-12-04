package com.share;

import android.os.Bundle;
public class MainActivity extends BaseActivity {
    protected void onCreate(Bundle
                                    b){super.onCreate(b);go(session.id()>0 &&
                    db.profile(session.id())!=null?DashboardActivity.class:LoginActivity.class,true);finish();}
}