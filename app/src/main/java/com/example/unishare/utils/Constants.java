package com.example.unishare.utils;

public class Constants {
    // Base URL for Supabase REST API - MUST end with a forward slash /
    public static final String SUPABASE_URL = "https://teumvsffhapfhvbkhofx.supabase.co/";
    
    // Your Supabase Anon Key
    public static final String SUPABASE_API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InRldW12c2ZmaGFwZmh2Ymtob2Z4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3Nzk4OTkyNDYsImV4cCI6MjA5NTQ3NTI0Nn0.VLowr-4hwP2aSMNprzUENDLLnEey6wpLfB_XoNP-X8A";

    // Social Auth
    public static final String GOOGLE_WEB_CLIENT_ID = "YOUR_GOOGLE_CLIENT_ID_HERE";

    public static final String ACADEMIC_RESOURCES_BUCKET = "academic-resources";
    public static final long MAX_RESOURCE_BYTES = 20L * 1024L * 1024L; // 20 MB

    // SharedPreferences Keys
    public static final String PREF_NAME = "UniSharePrefs";
    public static final String KEY_TOKEN = "access_token";
    public static final String KEY_USER_ID = "user_id";
    public static final String KEY_USER_EMAIL = "user_email";
}
