package com.paytrace.ui.utils;

import com.paytrace.models.Session;
import com.paytrace.models.enums.AccountType;
import com.paytrace.models.enums.TargetType;

public class SessionManager {

    private static SessionManager instance;
    private Session currentSession;

    private SessionManager() {}

    public static synchronized SessionManager getInstance() {
        if (instance == null) instance = new SessionManager();
        return instance;
    }

    public void setCurrentSession(Session s) { this.currentSession = s; }
    public Session getCurrentSession()       { return currentSession; }
    public boolean isLoggedIn()              { return currentSession != null && currentSession.isActive(); }

    public AccountType getCurrentRole()      { return currentSession == null ? null : currentSession.getRole(); }
    public String  getCurrentUserId()        { return currentSession == null ? null : currentSession.getUserId(); }
    public String  getCurrentSessionId()     { return currentSession == null ? null : currentSession.getSessionId(); }
    public TargetType getContextType()       { return currentSession == null ? null : currentSession.getContextType(); }
    public String  getContextId()            { return currentSession == null ? null : currentSession.getContextId(); }
    public String  getContextName()          { return currentSession == null ? null : currentSession.getContextName(); }

    public boolean isAdmin()         { return AccountType.ADMIN.equals(getCurrentRole()); }
    public boolean isAdministrator() { return AccountType.ADMINISTRATOR.equals(getCurrentRole()); }
    public boolean isUser()          { return AccountType.USER.equals(getCurrentRole()); }

    public String getRoleName()      { return getCurrentRole() == null ? "GUEST" : getCurrentRole().name(); }

    public void clearSession() { currentSession = null; }
}