"use strict";

const STATUS_LABELS = {
    NEW: "Новый",
    ASSIGNED: "Назначен",
    IN_PROGRESS: "В пути",
    COMPLETED: "Завершен",
    CANCELLED: "Отменен"
};

let pendingDelete = null;

document.addEventListener("DOMContentLoaded", () => {
    bindTabs();
    bindGlobalControls();
    bindFilterForm();
    bindOrderModal();
    bindDriverModal();
    bindTariffModal();
    bindClientModal();
    bindDeleteModal();
    refreshOrdersTab();
});

function bindTabs() {
    const buttons = document.querySelectorAll(".tab-button");
    buttons.forEach((button) => {
        button.addEventListener("click", () => {
            clearPageError();
            const tabName = button.dataset.tab;
            buttons.forEach((b) => b.classList.toggle("active", b === button));
            document.querySelectorAll(".tab-panel").forEach((panel) => {
                panel.classList.toggle("active", panel.id === "tab-" + tabName);
            });
            if (tabName === "orders") {
                refreshOrdersTab();
            } else if (tabName === "drivers") {
                loadDriversTable();
            } else if (tabName === "tariffs") {
                loadTariffsTable();
            } else if (tabName === "clients") {
                loadClientsTable();
            }
        });
    });
}

function bindGlobalControls() {
    document.getElementById("page-error-close").addEventListener("click", clearPageError);
    document.querySelectorAll("[data-close-modal]").forEach((button) => {
        button.addEventListener("click", () => closeModal(button.dataset.closeModal));
    });
}

function bindFilterForm() {
    document.getElementById("orders-filter-form").addEventListener("submit", (event) => {
        event.preventDefault();
        loadOrdersTable();
    });
    document.getElementById("filter-reset-btn").addEventListener("click", () => {
        document.getElementById("filter-address").value = "";
        document.getElementById("filter-status").value = "";
        document.getElementById("filter-tariff").value = "";
        document.getElementById("filter-driver").value = "";
        document.getElementById("filter-date-from").value = "";
        document.getElementById("filter-date-to").value = "";
        document.getElementById("filter-sort").value = "CREATED_AT_DESC";
        refreshOrdersTab();
    });
}

function bindOrderModal() {
    document.getElementById("add-order-btn").addEventListener("click", () => openOrderModal(null));
    document.getElementById("order-form").addEventListener("submit", async (event) => {
        event.preventDefault();
        hideBox("order-form-error");
        const id = document.getElementById("order-id").value;
        const payload = {
            clientId: document.getElementById("order-client").value,
            driverId: document.getElementById("order-driver").value,
            tariffId: document.getElementById("order-tariff").value,
            pickupAddress: document.getElementById("order-pickup").value,
            dropoffAddress: document.getElementById("order-dropoff").value,
            cost: document.getElementById("order-cost").value,
            status: document.getElementById("order-status").value,
            createdAt: document.getElementById("order-created-at").value
        };
        try {
            if (id) {
                await apiRequest("/api/orders/" + encodeURIComponent(id), "PUT", payload);
            } else {
                await apiRequest("/api/orders", "POST", payload);
            }
            closeModal("order-modal");
            await refreshOrdersTab();
        } catch (err) {
            showBox("order-form-error", err.message);
        }
    });
}

function bindDriverModal() {
    document.getElementById("add-driver-btn").addEventListener("click", () => openDriverModal(null));
    document.getElementById("driver-form").addEventListener("submit", async (event) => {
        event.preventDefault();
        hideBox("driver-form-error");
        const id = document.getElementById("driver-id").value;
        const payload = {
            fullName: document.getElementById("driver-full-name").value,
            phone: document.getElementById("driver-phone").value,
            carModel: document.getElementById("driver-car-model").value,
            licensePlate: document.getElementById("driver-license-plate").value,
            active: String(document.getElementById("driver-active").checked)
        };
        try {
            if (id) {
                await apiRequest("/api/drivers/" + encodeURIComponent(id), "PUT", payload);
            } else {
                await apiRequest("/api/drivers", "POST", payload);
            }
            closeModal("driver-modal");
            await loadDriversTable();
        } catch (err) {
            showBox("driver-form-error", err.message);
        }
    });
}

function bindTariffModal() {
    document.getElementById("add-tariff-btn").addEventListener("click", () => openTariffModal(null));
    document.getElementById("tariff-form").addEventListener("submit", async (event) => {
        event.preventDefault();
        hideBox("tariff-form-error");
        const id = document.getElementById("tariff-id").value;
        const payload = {
            name: document.getElementById("tariff-name").value,
            basePrice: document.getElementById("tariff-base-price").value,
            pricePerKm: document.getElementById("tariff-price-per-km").value,
            description: document.getElementById("tariff-description").value
        };
        try {
            if (id) {
                await apiRequest("/api/tariffs/" + encodeURIComponent(id), "PUT", payload);
            } else {
                await apiRequest("/api/tariffs", "POST", payload);
            }
            closeModal("tariff-modal");
            await loadTariffsTable();
        } catch (err) {
            showBox("tariff-form-error", err.message);
        }
    });
}

function bindClientModal() {
    document.getElementById("add-client-btn").addEventListener("click", () => openClientModal(null));
    document.getElementById("client-form").addEventListener("submit", async (event) => {
        event.preventDefault();
        hideBox("client-form-error");
        const id = document.getElementById("client-id").value;
        const payload = {
            fullName: document.getElementById("client-full-name").value,
            phone: document.getElementById("client-phone").value
        };
        try {
            if (id) {
                await apiRequest("/api/clients/" + encodeURIComponent(id), "PUT", payload);
            } else {
                await apiRequest("/api/clients", "POST", payload);
            }
            closeModal("client-modal");
            await loadClientsTable();
        } catch (err) {
            showBox("client-form-error", err.message);
        }
    });
}

function bindDeleteModal() {
    document.getElementById("delete-confirm-btn").addEventListener("click", async () => {
        if (!pendingDelete) {
            return;
        }
        hideBox("delete-modal-error");
        try {
            await apiRequest(pendingDelete.url, "DELETE");
            const onSuccess = pendingDelete.onSuccess;
            pendingDelete = null;
            closeModal("delete-modal");
            await onSuccess();
        } catch (err) {
            showBox("delete-modal-error", err.message);
        }
    });
}

async function refreshOrdersTab() {
    try {
        clearPageError();
        const tariffs = await apiRequest("/api/tariffs", "GET");
        const drivers = await apiRequest("/api/drivers", "GET");
        fillFilterSelect("filter-tariff", "Все тарифы", tariffs, (item) => item.name);
        fillFilterSelect("filter-driver", "Все водители", drivers, (item) => item.fullName);
        await loadOrdersTable();
    } catch (err) {
        showPageError(err.message);
    }
}

async function loadOrdersTable() {
    try {
        clearPageError();
        const params = new URLSearchParams();
        appendIfNotBlank(params, "address", document.getElementById("filter-address").value);
        appendIfNotBlank(params, "status", document.getElementById("filter-status").value);
        appendIfNotBlank(params, "tariffId", document.getElementById("filter-tariff").value);
        appendIfNotBlank(params, "driverId", document.getElementById("filter-driver").value);
        appendIfNotBlank(params, "dateFrom", document.getElementById("filter-date-from").value);
        appendIfNotBlank(params, "dateTo", document.getElementById("filter-date-to").value);
        appendIfNotBlank(params, "sort", document.getElementById("filter-sort").value);

        const queryString = params.toString();
        const url = queryString ? "/api/orders?" + queryString : "/api/orders";
        const orders = await apiRequest(url, "GET");
        renderOrders(orders);
    } catch (err) {
        showPageError(err.message);
    }
}

function renderOrders(orders) {
    const tbody = document.getElementById("orders-tbody");
    tbody.innerHTML = "";
    if (orders.length === 0) {
        appendEmptyRow(tbody, 10, "Заказы не найдены.");
        return;
    }
    orders.forEach((order) => {
        const row = document.createElement("tr");
        row.appendChild(createCell(order.id, "cell-number"));
        row.appendChild(createCell(formatDateTime(order.createdAt)));
        row.appendChild(createCell(order.pickupAddress));
        row.appendChild(createCell(order.dropoffAddress));
        row.appendChild(createCell(order.clientName));
        row.appendChild(createCell(order.driverName));
        row.appendChild(createCell(order.tariffName));
        row.appendChild(createCell(formatAmount(order.cost), "cell-number"));
        row.appendChild(createCell(STATUS_LABELS[order.status] || order.status));
        row.appendChild(createActionsCell(
            () => openOrderModal(order.id),
            () => openDeleteModal(
                "Удалить заказ #" + order.id + "?",
                "/api/orders/" + encodeURIComponent(order.id),
                refreshOrdersTab
            )
        ));
        tbody.appendChild(row);
    });
}

async function loadDriversTable() {
    try {
        clearPageError();
        const drivers = await apiRequest("/api/drivers", "GET");
        const tbody = document.getElementById("drivers-tbody");
        tbody.innerHTML = "";
        if (drivers.length === 0) {
            appendEmptyRow(tbody, 7, "Водители отсутствуют.");
            return;
        }
        drivers.forEach((driver) => {
            const row = document.createElement("tr");
            row.appendChild(createCell(driver.id, "cell-number"));
            row.appendChild(createCell(driver.fullName));
            row.appendChild(createCell(driver.phone));
            row.appendChild(createCell(driver.carModel));
            row.appendChild(createCell(driver.licensePlate));
            row.appendChild(createCell(driver.active ? "Да" : "Нет"));
            row.appendChild(createActionsCell(
                () => openDriverModal(driver.id),
                () => openDeleteModal(
                    "Удалить водителя \"" + driver.fullName + "\"?",
                    "/api/drivers/" + encodeURIComponent(driver.id),
                    loadDriversTable
                )
            ));
            tbody.appendChild(row);
        });
    } catch (err) {
        showPageError(err.message);
    }
}

async function loadTariffsTable() {
    try {
        clearPageError();
        const tariffs = await apiRequest("/api/tariffs", "GET");
        const tbody = document.getElementById("tariffs-tbody");
        tbody.innerHTML = "";
        if (tariffs.length === 0) {
            appendEmptyRow(tbody, 6, "Тарифы отсутствуют.");
            return;
        }
        tariffs.forEach((tariff) => {
            const row = document.createElement("tr");
            row.appendChild(createCell(tariff.id, "cell-number"));
            row.appendChild(createCell(tariff.name));
            row.appendChild(createCell(formatAmount(tariff.basePrice), "cell-number"));
            row.appendChild(createCell(formatAmount(tariff.pricePerKm), "cell-number"));
            row.appendChild(createCell(tariff.description || ""));
            row.appendChild(createActionsCell(
                () => openTariffModal(tariff.id),
                () => openDeleteModal(
                    "Удалить тариф \"" + tariff.name + "\"?",
                    "/api/tariffs/" + encodeURIComponent(tariff.id),
                    loadTariffsTable
                )
            ));
            tbody.appendChild(row);
        });
    } catch (err) {
        showPageError(err.message);
    }
}

async function loadClientsTable() {
    try {
        clearPageError();
        const clients = await apiRequest("/api/clients", "GET");
        const tbody = document.getElementById("clients-tbody");
        tbody.innerHTML = "";
        if (clients.length === 0) {
            appendEmptyRow(tbody, 4, "Клиенты отсутствуют.");
            return;
        }
        clients.forEach((client) => {
            const row = document.createElement("tr");
            row.appendChild(createCell(client.id, "cell-number"));
            row.appendChild(createCell(client.fullName));
            row.appendChild(createCell(client.phone));
            row.appendChild(createActionsCell(
                () => openClientModal(client.id),
                () => openDeleteModal(
                    "Удалить клиента \"" + client.fullName + "\"?",
                    "/api/clients/" + encodeURIComponent(client.id),
                    loadClientsTable
                )
            ));
            tbody.appendChild(row);
        });
    } catch (err) {
        showPageError(err.message);
    }
}

async function openOrderModal(orderId) {
    hideBox("order-form-error");
    clearPageError();
    try {
        const clients = await apiRequest("/api/clients", "GET");
        const drivers = await apiRequest("/api/drivers", "GET");
        const tariffs = await apiRequest("/api/tariffs", "GET");

        if (clients.length === 0 || drivers.length === 0 || tariffs.length === 0) {
            showPageError("Для создания заказа требуется хотя бы один клиент, один водитель и один тариф.");
            return;
        }

        fillEntitySelect("order-client", clients, (c) => c.fullName + " (" + c.phone + ")");
        fillEntitySelect(
            "order-driver",
            drivers,
            (d) => d.fullName + " — " + d.carModel + (d.active ? "" : " [не активен]")
        );
        fillEntitySelect("order-tariff", tariffs, (t) => t.name);

        if (orderId === null) {
            document.getElementById("order-modal-title").textContent = "Новый заказ";
            document.getElementById("order-id").value = "";
            document.getElementById("order-pickup").value = "";
            document.getElementById("order-dropoff").value = "";
            document.getElementById("order-cost").value = "";
            document.getElementById("order-status").value = "NEW";
            document.getElementById("order-created-at").value = currentDateTimeString();
        } else {
            const order = await apiRequest("/api/orders/" + encodeURIComponent(orderId), "GET");
            document.getElementById("order-modal-title").textContent = "Редактирование заказа #" + order.id;
            document.getElementById("order-id").value = String(order.id);
            document.getElementById("order-client").value = String(order.clientId);
            document.getElementById("order-driver").value = String(order.driverId);
            document.getElementById("order-tariff").value = String(order.tariffId);
            document.getElementById("order-pickup").value = order.pickupAddress;
            document.getElementById("order-dropoff").value = order.dropoffAddress;
            document.getElementById("order-cost").value = formatAmount(order.cost);
            document.getElementById("order-status").value = order.status;
            document.getElementById("order-created-at").value = formatDateTime(order.createdAt);
        }
        openModal("order-modal");
    } catch (err) {
        showPageError(err.message);
    }
}

async function openDriverModal(driverId) {
    hideBox("driver-form-error");
    clearPageError();
    try {
        if (driverId === null) {
            document.getElementById("driver-modal-title").textContent = "Новый водитель";
            document.getElementById("driver-id").value = "";
            document.getElementById("driver-full-name").value = "";
            document.getElementById("driver-phone").value = "";
            document.getElementById("driver-car-model").value = "";
            document.getElementById("driver-license-plate").value = "";
            document.getElementById("driver-active").checked = true;
        } else {
            const driver = await apiRequest("/api/drivers/" + encodeURIComponent(driverId), "GET");
            document.getElementById("driver-modal-title").textContent = "Редактирование водителя #" + driver.id;
            document.getElementById("driver-id").value = String(driver.id);
            document.getElementById("driver-full-name").value = driver.fullName;
            document.getElementById("driver-phone").value = driver.phone;
            document.getElementById("driver-car-model").value = driver.carModel;
            document.getElementById("driver-license-plate").value = driver.licensePlate;
            document.getElementById("driver-active").checked = Boolean(driver.active);
        }
        openModal("driver-modal");
    } catch (err) {
        showPageError(err.message);
    }
}

async function openTariffModal(tariffId) {
    hideBox("tariff-form-error");
    clearPageError();
    try {
        if (tariffId === null) {
            document.getElementById("tariff-modal-title").textContent = "Новый тариф";
            document.getElementById("tariff-id").value = "";
            document.getElementById("tariff-name").value = "";
            document.getElementById("tariff-base-price").value = "";
            document.getElementById("tariff-price-per-km").value = "";
            document.getElementById("tariff-description").value = "";
        } else {
            const tariff = await apiRequest("/api/tariffs/" + encodeURIComponent(tariffId), "GET");
            document.getElementById("tariff-modal-title").textContent = "Редактирование тарифа #" + tariff.id;
            document.getElementById("tariff-id").value = String(tariff.id);
            document.getElementById("tariff-name").value = tariff.name;
            document.getElementById("tariff-base-price").value = formatAmount(tariff.basePrice);
            document.getElementById("tariff-price-per-km").value = formatAmount(tariff.pricePerKm);
            document.getElementById("tariff-description").value = tariff.description || "";
        }
        openModal("tariff-modal");
    } catch (err) {
        showPageError(err.message);
    }
}

async function openClientModal(clientId) {
    hideBox("client-form-error");
    clearPageError();
    try {
        if (clientId === null) {
            document.getElementById("client-modal-title").textContent = "Новый клиент";
            document.getElementById("client-id").value = "";
            document.getElementById("client-full-name").value = "";
            document.getElementById("client-phone").value = "";
        } else {
            const client = await apiRequest("/api/clients/" + encodeURIComponent(clientId), "GET");
            document.getElementById("client-modal-title").textContent = "Редактирование клиента #" + client.id;
            document.getElementById("client-id").value = String(client.id);
            document.getElementById("client-full-name").value = client.fullName;
            document.getElementById("client-phone").value = client.phone;
        }
        openModal("client-modal");
    } catch (err) {
        showPageError(err.message);
    }
}

function openDeleteModal(text, url, onSuccess) {
    hideBox("delete-modal-error");
    document.getElementById("delete-modal-text").textContent = text;
    pendingDelete = { url, onSuccess };
    openModal("delete-modal");
}

function fillFilterSelect(selectId, defaultLabel, items, labelFn) {
    const select = document.getElementById(selectId);
    const previousValue = select.value;
    select.innerHTML = "";
    const defaultOption = document.createElement("option");
    defaultOption.value = "";
    defaultOption.textContent = defaultLabel;
    select.appendChild(defaultOption);
    items.forEach((item) => {
        const option = document.createElement("option");
        option.value = String(item.id);
        option.textContent = labelFn(item);
        select.appendChild(option);
    });
    const stillExists = Array.from(select.options).some((opt) => opt.value === previousValue);
    select.value = stillExists ? previousValue : "";
}

function fillEntitySelect(selectId, items, labelFn) {
    const select = document.getElementById(selectId);
    select.innerHTML = "";
    items.forEach((item) => {
        const option = document.createElement("option");
        option.value = String(item.id);
        option.textContent = labelFn(item);
        select.appendChild(option);
    });
}

function createCell(text, className) {
    const td = document.createElement("td");
    td.textContent = text === null || text === undefined ? "" : String(text);
    if (className) {
        td.className = className;
    }
    return td;
}

function createActionsCell(onEdit, onDelete) {
    const td = document.createElement("td");
    const wrapper = document.createElement("div");
    wrapper.className = "cell-actions";

    const editBtn = document.createElement("button");
    editBtn.type = "button";
    editBtn.className = "btn btn-secondary btn-sm";
    editBtn.textContent = "Изменить";
    editBtn.addEventListener("click", onEdit);

    const deleteBtn = document.createElement("button");
    deleteBtn.type = "button";
    deleteBtn.className = "btn btn-danger btn-sm";
    deleteBtn.textContent = "Удалить";
    deleteBtn.addEventListener("click", onDelete);

    wrapper.appendChild(editBtn);
    wrapper.appendChild(deleteBtn);
    td.appendChild(wrapper);
    return td;
}

function appendEmptyRow(tbody, colSpan, message) {
    const row = document.createElement("tr");
    const cell = document.createElement("td");
    cell.colSpan = colSpan;
    cell.className = "empty-cell";
    cell.textContent = message;
    row.appendChild(cell);
    tbody.appendChild(row);
}

function appendIfNotBlank(params, key, value) {
    if (value !== null && value !== undefined && value.trim() !== "") {
        params.append(key, value.trim());
    }
}

function formatDateTime(value) {
    if (!value) {
        return "";
    }
    return String(value).replace("T", " ").slice(0, 16);
}

function formatAmount(value) {
    if (value === null || value === undefined || value === "") {
        return "";
    }
    return Number(value).toFixed(2);
}

function currentDateTimeString() {
    const now = new Date();
    const pad = (num) => String(num).padStart(2, "0");
    return now.getFullYear() + "-" + pad(now.getMonth() + 1) + "-" + pad(now.getDate())
        + " " + pad(now.getHours()) + ":" + pad(now.getMinutes());
}

function openModal(modalId) {
    document.getElementById(modalId).classList.remove("hidden");
}

function closeModal(modalId) {
    document.getElementById(modalId).classList.add("hidden");
}

function showPageError(message) {
    document.getElementById("page-error-text").textContent = message;
    document.getElementById("page-error").classList.remove("hidden");
}

function clearPageError() {
    document.getElementById("page-error").classList.add("hidden");
    document.getElementById("page-error-text").textContent = "";
}

function showBox(id, message) {
    const box = document.getElementById(id);
    box.textContent = message;
    box.classList.remove("hidden");
}

function hideBox(id) {
    const box = document.getElementById(id);
    box.classList.add("hidden");
    box.textContent = "";
}

async function apiRequest(url, method, body) {
    const options = {
        method,
        headers: {}
    };
    if (body !== undefined) {
        options.headers["Content-Type"] = "application/json; charset=UTF-8";
        options.body = JSON.stringify(body);
    }
    const response = await fetch(url, options);
    const text = await response.text();
    let data = null;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch (parseErr) {
            data = null;
        }
    }
    if (!response.ok) {
        const message = data && data.error
            ? data.error
            : "Ошибка запроса к серверу (HTTP " + response.status + ").";
        throw new Error(message);
    }
    return data;
}
