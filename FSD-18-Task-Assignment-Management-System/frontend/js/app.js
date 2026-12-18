(function () {
    const authSection = document.getElementById("auth-section");
    const managerDashboard = document.getElementById("manager-dashboard");
    const memberDashboard = document.getElementById("member-dashboard");
    const userControls = document.getElementById("user-controls");
    const userNameLabel = document.getElementById("user-name-label");
    const userRoleBadge = document.getElementById("user-role-badge");
    const toastEl = document.getElementById("toast");

    const loginForm = document.getElementById("login-form");
    const registerForm = document.getElementById("register-form");
    const tabLogin = document.getElementById("tab-login");
    const tabRegister = document.getElementById("tab-register");
    const apiUrlInput = document.getElementById("api-url-input");
    const saveApiUrlBtn = document.getElementById("save-api-url-btn");
    const apiStatusEl = document.getElementById("api-status");
    const loginSubmitBtn = document.getElementById("login-submit-btn");
    const registerSubmitBtn = document.getElementById("register-submit-btn");

    let currentUser = null;
    let toastTimer = null;

    function todayIso() {
        const now = new Date();
        const yyyy = now.getFullYear();
        const mm = String(now.getMonth() + 1).padStart(2, "0");
        const dd = String(now.getDate()).padStart(2, "0");
        return `${yyyy}-${mm}-${dd}`;
    }

    function showToast(message, type = "success") {
        clearTimeout(toastTimer);
        toastEl.textContent = message;
        toastEl.className = `toast ${type}`;
        toastTimer = setTimeout(() => {
            toastEl.classList.add("hidden");
        }, 4800);
    }

    function escapeHtml(text) {
        const div = document.createElement("div");
        div.textContent = text == null ? "" : String(text);
        return div.innerHTML;
    }

    function switchAuthTab(tab) {
        const isLogin = tab === "login";
        tabLogin.classList.toggle("active", isLogin);
        tabRegister.classList.toggle("active", !isLogin);
        loginForm.classList.toggle("hidden", !isLogin);
        registerForm.classList.toggle("hidden", isLogin);
    }

    function setDefaultDates() {
        const today = todayIso();
        document.getElementById("task-start-date").value = today;
        document.getElementById("task-assignment-date").value = today;
        document.getElementById("assign-date").value = today;
        if (!document.getElementById("task-deadline").value) {
            const nextWeek = new Date(Date.now() + 7 * 86400000).toISOString().slice(0, 10);
            document.getElementById("task-deadline").value = nextWeek;
        }
    }

    function renderRoleView() {
        authSection.classList.add("hidden");
        managerDashboard.classList.add("hidden");
        memberDashboard.classList.add("hidden");
        userControls.classList.add("hidden");

        if (!currentUser) {
            authSection.classList.remove("hidden");
            return;
        }

        userControls.classList.remove("hidden");
        userNameLabel.textContent = `${currentUser.name} (${currentUser.email})`;
        userRoleBadge.textContent = currentUser.role;

        if (currentUser.role === "MANAGER") {
            managerDashboard.classList.remove("hidden");
            setDefaultDates();
            loadManagerDashboard();
        } else if (currentUser.role === "MEMBER") {
            memberDashboard.classList.remove("hidden");
            loadMemberDashboard();
        }
    }

    async function loadManagerDashboard() {
        try {
            const [tasksRes, membersRes] = await Promise.all([
                window.ApiClient.getAllTasks(),
                window.ApiClient.getMembers()
            ]);
            const tasks = tasksRes.data || [];
            const members = membersRes.data || [];

            const totalAssignments = tasks.reduce((sum, t) => sum + (t.assignments ? t.assignments.length : 0), 0);
            document.getElementById("mgr-stat-tasks").textContent = tasks.length;
            document.getElementById("mgr-stat-pending").textContent = tasks.filter(t => t.status === "PENDING").length;
            document.getElementById("mgr-stat-progress").textContent = tasks.filter(t => t.status === "IN_PROGRESS").length;
            document.getElementById("mgr-stat-completed").textContent = tasks.filter(t => t.status === "COMPLETED").length;
            document.getElementById("mgr-stat-assignments").textContent = totalAssignments;

            populateManagerDropdowns(tasks, members);
            renderManagerTasks(tasks);
        } catch (err) {
            showToast(err.message, "error");
            if (err.status === 401) {
                currentUser = null;
                renderRoleView();
            }
        }
    }

    function populateManagerDropdowns(tasks, members) {
        const taskMemberSel = document.getElementById("task-member-id");
        const assignMemberSel = document.getElementById("assign-member-id");
        const assignTaskSel = document.getElementById("assign-task-id");

        const memberOptions = members.map(m =>
            `<option value="${escapeHtml(m.id)}">${escapeHtml(m.name)} (${escapeHtml(m.email)})</option>`
        ).join("");

        taskMemberSel.innerHTML = `<option value="">-- Create unassigned --</option>${memberOptions}`;
        assignMemberSel.innerHTML = `<option value="">-- Select member --</option>${memberOptions}`;

        const taskOptions = tasks.map(t =>
            `<option value="${escapeHtml(t.id)}">${escapeHtml(t.title)} (Due: ${escapeHtml(t.deadline)})</option>`
        ).join("");
        assignTaskSel.innerHTML = `<option value="">-- Select task --</option>${taskOptions}`;
    }

    function renderManagerTasks(tasks) {
        const container = document.getElementById("mgr-tasks-list");
        if (!tasks.length) {
            container.innerHTML = `<div class="empty-state">No tasks created yet. Create a task on the left.</div>`;
            return;
        }

        container.innerHTML = tasks.map(task => {
            const assignmentsHtml = (task.assignments && task.assignments.length)
                ? `<div class="assignments-sublist">
                    <strong>Assigned Members (${task.assignments.length}):</strong>
                    ${task.assignments.map(a => `
                        <div class="assignment-row">
                            <span>
                                <strong>${escapeHtml(a.memberName)}</strong> (${escapeHtml(a.memberEmail)})
                                — Assigned: ${escapeHtml(a.assignmentDate)}
                                ${a.progressNote ? `<br/><span class="muted">Note: ${escapeHtml(a.progressNote)}</span>` : ""}
                            </span>
                            <span class="pill pill-${escapeHtml(a.progressStatus)}">${escapeHtml(a.progressStatus)}</span>
                        </div>
                    `).join("")}
                   </div>`
                : `<p class="muted">Not yet assigned to any member.</p>`;

            return `
                <article class="task-card">
                    <div class="task-top">
                        <div>
                            <div class="task-title">${escapeHtml(task.title)}</div>
                            <div class="task-meta">
                                <span>Start: ${escapeHtml(task.startDate)}</span>
                                <span>Deadline: <strong>${escapeHtml(task.deadline)}</strong></span>
                                <span>Created By: ${escapeHtml(task.createdByName || "Manager")}</span>
                            </div>
                        </div>
                        <span class="pill pill-${escapeHtml(task.status)}">${escapeHtml(task.status)}</span>
                    </div>
                    ${task.description ? `<p>${escapeHtml(task.description)}</p>` : ""}
                    ${assignmentsHtml}
                </article>
            `;
        }).join("");
    }

    async function loadMemberDashboard() {
        try {
            const res = await window.ApiClient.getMyAssignments();
            const items = res.data || [];

            document.getElementById("mem-stat-total").textContent = items.length;
            document.getElementById("mem-stat-assigned").textContent = items.filter(a => a.progressStatus === "ASSIGNED").length;
            document.getElementById("mem-stat-progress").textContent = items.filter(a => a.progressStatus === "IN_PROGRESS").length;
            document.getElementById("mem-stat-completed").textContent = items.filter(a => a.progressStatus === "COMPLETED").length;

            renderMemberAssignments(items);
        } catch (err) {
            showToast(err.message, "error");
            if (err.status === 401) {
                currentUser = null;
                renderRoleView();
            }
        }
    }

    function renderMemberAssignments(items) {
        const container = document.getElementById("member-assignments-list");
        if (!items.length) {
            container.innerHTML = `<div class="empty-state">No tasks have been assigned to you yet.</div>`;
            return;
        }

        container.innerHTML = items.map(a => `
            <article class="task-card">
                <div class="task-top">
                    <div>
                        <div class="task-title">${escapeHtml(a.taskTitle)}</div>
                        <div class="task-meta">
                            <span>Assigned: ${escapeHtml(a.assignmentDate)}</span>
                            <span>Start: ${escapeHtml(a.startDate)}</span>
                            <span>Deadline: <strong>${escapeHtml(a.deadline)}</strong></span>
                            <span>Assigned By: ${escapeHtml(a.assignedByName || "Manager")}</span>
                        </div>
                    </div>
                    <span class="pill pill-${escapeHtml(a.progressStatus)}">${escapeHtml(a.progressStatus)}</span>
                </div>
                ${a.taskDescription ? `<p>${escapeHtml(a.taskDescription)}</p>` : ""}
                <form class="progress-form" data-assignment-id="${escapeHtml(a.id)}">
                    <select name="progressStatus" required>
                        <option value="ASSIGNED" ${a.progressStatus === "ASSIGNED" ? "selected" : ""}>ASSIGNED</option>
                        <option value="IN_PROGRESS" ${a.progressStatus === "IN_PROGRESS" ? "selected" : ""}>IN_PROGRESS</option>
                        <option value="COMPLETED" ${a.progressStatus === "COMPLETED" ? "selected" : ""}>COMPLETED</option>
                    </select>
                    <input type="text" name="progressNote" maxlength="500" value="${escapeHtml(a.progressNote || "")}" placeholder="Optional progress note..." />
                    <button class="btn btn-primary btn-sm" type="submit">Update Progress</button>
                </form>
            </article>
        `).join("");

        container.querySelectorAll(".progress-form").forEach(form => {
            form.addEventListener("submit", async (e) => {
                e.preventDefault();
                const assignmentId = form.dataset.assignmentId;
                const progressStatus = form.elements.progressStatus.value;
                const progressNote = form.elements.progressNote.value.trim();
                try {
                    await window.ApiClient.updateProgress(assignmentId, { progressStatus, progressNote });
                    showToast("Task progress updated!");
                    loadMemberDashboard();
                } catch (err) {
                    showToast(err.message, "error");
                }
            });
        });
    }

    tabLogin.addEventListener("click", () => switchAuthTab("login"));
    tabRegister.addEventListener("click", () => switchAuthTab("register"));

    async function checkBackendHealth() {
        apiStatusEl.textContent = "Checking / waking backend server (free tier may take ~60s)...";
        apiStatusEl.className = "api-status checking";
        try {
            await window.ApiClient.health();
            apiStatusEl.textContent = `Backend Online (${window.AppConfig.getApiBaseUrl()})`;
            apiStatusEl.className = "api-status ready";
        } catch (err) {
            apiStatusEl.textContent = `Backend waking or unreachable: ${err.message}`;
            apiStatusEl.className = "api-status error";
        }
    }

    apiUrlInput.value = window.AppConfig.getApiBaseUrl();
    saveApiUrlBtn.addEventListener("click", () => {
        const updated = window.AppConfig.setApiBaseUrl(apiUrlInput.value);
        apiUrlInput.value = updated;
        showToast(`Backend API URL updated to ${updated}`);
        checkBackendHealth();
    });

    loginForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        loginSubmitBtn.disabled = true;
        loginSubmitBtn.textContent = "Signing in... (waking server if idle)";
        try {
            const res = await window.ApiClient.login({
                email: document.getElementById("login-email").value.trim(),
                password: document.getElementById("login-password").value
            });
            window.ApiClient.setSession(res.data.token, res.data.user);
            currentUser = res.data.user;
            loginForm.reset();
            showToast(`Welcome back, ${currentUser.name}!`);
            renderRoleView();
        } catch (err) {
            showToast(err.message, "error");
        } finally {
            loginSubmitBtn.disabled = false;
            loginSubmitBtn.textContent = "Login";
        }
    });

    registerForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        registerSubmitBtn.disabled = true;
        registerSubmitBtn.textContent = "Creating account... (waking server if idle)";
        try {
            const res = await window.ApiClient.register({
                name: document.getElementById("reg-name").value.trim(),
                email: document.getElementById("reg-email").value.trim(),
                password: document.getElementById("reg-password").value,
                role: document.getElementById("reg-role").value
            });
            showToast(`Registered ${res.data.email} as ${res.data.role}. Please log in.`);
            document.getElementById("login-email").value = res.data.email;
            registerForm.reset();
            switchAuthTab("login");
        } catch (err) {
            showToast(err.message, "error");
        } finally {
            registerSubmitBtn.disabled = false;
            registerSubmitBtn.textContent = "Register";
        }
    });

    document.getElementById("logout-btn").addEventListener("click", () => {
        window.ApiClient.clearSession();
        currentUser = null;
        showToast("Logged out successfully.");
        renderRoleView();
    });

    document.getElementById("create-task-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        const startDate = document.getElementById("task-start-date").value;
        const deadline = document.getElementById("task-deadline").value;
        const assignmentDate = document.getElementById("task-assignment-date").value;
        const memberId = document.getElementById("task-member-id").value || null;

        try {
            await window.ApiClient.createTask({
                title: document.getElementById("task-title").value.trim(),
                description: document.getElementById("task-desc").value.trim(),
                startDate,
                deadline,
                memberId,
                assignmentDate
            });
            e.target.reset();
            setDefaultDates();
            showToast("Task created successfully!");
            loadManagerDashboard();
        } catch (err) {
            showToast(err.message, "error");
        }
    });

    document.getElementById("assign-task-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        try {
            await window.ApiClient.assignTask({
                taskId: document.getElementById("assign-task-id").value,
                memberId: document.getElementById("assign-member-id").value,
                assignmentDate: document.getElementById("assign-date").value
            });
            showToast("Task assigned to member!");
            loadManagerDashboard();
        } catch (err) {
            showToast(err.message, "error");
        }
    });

    document.getElementById("mgr-refresh-btn").addEventListener("click", loadManagerDashboard);
    document.getElementById("mem-refresh-btn").addEventListener("click", loadMemberDashboard);

    async function init() {
        checkBackendHealth();
        const token = window.ApiClient.getToken();
        if (token) {
            try {
                const me = await window.ApiClient.me();
                currentUser = me.data;
                window.ApiClient.setSession(token, currentUser);
            } catch {
                window.ApiClient.clearSession();
                currentUser = null;
            }
        }
        renderRoleView();
    }

    init();
})();
