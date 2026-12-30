let activeFilter = 'all';
let searchKeyword = '';
let pendingDeletePlate = null;
let searchTimer = null;

document.addEventListener('DOMContentLoaded', () => {
    bindEvents();
    checkHealth();
    loadCars();
    loadBookings();
});

function bindEvents() {
    document.querySelectorAll('.tab-btn').forEach((btn) => {
        btn.addEventListener('click', () => {
            document.querySelectorAll('.tab-btn').forEach((item) => item.classList.remove('active'));
            btn.classList.add('active');
            activeFilter = btn.dataset.filter;
            loadCars();
        });
    });

    const searchInput = document.getElementById('search-input');
    searchInput.addEventListener('input', () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => {
            searchKeyword = searchInput.value.trim();
            loadCars();
        }, 180);
    });

    document.getElementById('open-add-btn').addEventListener('click', () => {
        document.getElementById('add-form').reset();
        document.getElementById('add-price').value = '100';
        hideFormError('add-error');
        openModal('add-modal');
    });

    document.getElementById('refresh-bookings-btn').addEventListener('click', () => {
        checkHealth();
        loadBookings(true);
    });

    document.querySelectorAll('[data-close]').forEach((btn) => {
        btn.addEventListener('click', () => closeModal(btn.dataset.close));
    });

    document.getElementById('rent-begin').addEventListener('change', refreshRentQuote);
    document.getElementById('rent-end').addEventListener('change', refreshRentQuote);

    document.getElementById('rent-form').addEventListener('submit', submitRent);
    document.getElementById('add-form').addEventListener('submit', submitAddCar);
    document.getElementById('confirm-delete-btn').addEventListener('click', confirmDeleteCar);
}

async function callApi(method, url, body = null, recordLog = true) {
    const options = { method, headers: {} };
    if (body !== null) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }

    const response = await fetch(url, options);
    const text = await response.text();
    let payload = text;
    try {
        payload = text ? JSON.parse(text) : { message: 'No Content' };
    } catch {
    }

    if (recordLog) {
        updateApiLog(method, url, response.status, payload);
    }

    if (!response.ok) {
        const message = (payload && (payload.error || payload.message))
            ? (payload.error || payload.message)
            : `Request failed (HTTP ${response.status})`;
        throw new Error(message);
    }

    return payload;
}

function updateApiLog(method, url, status, payload) {
    document.getElementById('log-method').textContent = method;
    document.getElementById('log-url').textContent = url;

    const statusEl = document.getElementById('log-status');
    statusEl.textContent = String(status);
    statusEl.className = `status-tag ${status >= 200 && status < 300 ? 'ok' : 'err'}`;

    const formatted = typeof payload === 'string' ? payload : JSON.stringify(payload, null, 2);
    document.getElementById('log-body').textContent = formatted;
}

async function checkHealth() {
    const pill = document.getElementById('health-status');
    const text = document.getElementById('health-text');
    const billingPill = document.getElementById('billing-status');
    const billingText = document.getElementById('billing-text');
    try {
        const data = await callApi('GET', '/health', null, false);
        const up = data.status === 'UP';
        pill.className = `health-pill ${up ? 'up' : 'down'}`;
        text.textContent = up ? 'API UP' : `API ${data.status}`;

        const billingUp = data.billingService === 'UP';
        billingPill.className = `health-pill ${billingUp ? 'up' : 'down'}`;
        billingText.textContent = billingUp ? 'Billing UP' : 'Billing Offline';
    } catch {
        pill.className = 'health-pill down';
        text.textContent = 'Offline';
        billingPill.className = 'health-pill down';
        billingText.textContent = 'Billing Offline';
    }
}

async function loadCars(recordLog = true) {
    try {
        const params = new URLSearchParams();
        if (activeFilter === 'available') {
            params.set('available', 'true');
        } else if (activeFilter === 'rented') {
            params.set('available', 'false');
        }
        if (searchKeyword) {
            params.set('q', searchKeyword);
        }

        const query = params.toString();
        const url = query ? `/cars?${query}` : '/cars';

        const [allCars, filteredCars] = await Promise.all([
            callApi('GET', '/cars', null, false),
            callApi('GET', url, null, recordLog)
        ]);

        updateSummary(allCars);
        renderTable(filteredCars);
    } catch (err) {
        showToast(err.message, true);
    }
}

async function loadBookings(recordLog = false) {
    const tbody = document.getElementById('booking-tbody');
    const meta = document.getElementById('bookings-meta');
    try {
        const data = await callApi('GET', '/cars/bookings', null, recordLog);
        if (!data.billingServiceUp) {
            meta.textContent = 'billing-service offline';
            tbody.innerHTML = '<tr><td colspan="7" class="empty-row">Billing microservice is not connected (single-service mode).</td></tr>';
            return;
        }
        const list = data.bookings || [];
        meta.textContent = `${list.length} records · via REST / gRPC`;
        if (list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" class="empty-row">No bookings recorded yet.</td></tr>';
            return;
        }
        tbody.innerHTML = '';
        list.forEach((b) => {
            const tr = document.createElement('tr');
            const discountTag = b.discountPercent > 0 ? ` (-${b.discountPercent}%)` : '';
            const period = b.beginDate && b.endDate
                ? `${escapeHtml(b.beginDate)} → ${escapeHtml(b.endDate)}`
                : '—';
            const isClosed = b.status === 'CLOSED';
            tr.innerHTML = `
                <td>#${b.id}</td>
                <td><span class="plate-code">${escapeHtml(b.plateNumber)}</span></td>
                <td class="dates-cell">${period}</td>
                <td>${b.days}d</td>
                <td class="rate-cell">€${b.totalPrice}${discountTag}</td>
                <td>
                    <span class="badge ${isClosed ? 'badge-available' : 'badge-rented'}">
                        ${escapeHtml(b.status)}
                    </span>
                </td>
                <td class="receipt-name">${escapeHtml(b.receiptFile || '—')}</td>
            `;
            tbody.appendChild(tr);
        });
    } catch {
        meta.textContent = 'unavailable';
    }
}

function updateSummary(allCars) {
    const total = allCars.length;
    const rented = allCars.filter((car) => car.rented).length;
    const available = total - rented;
    document.getElementById('fleet-summary').textContent =
        `${total} cars · ${available} available · ${rented} rented`;
}

function renderTable(cars) {
    const tbody = document.getElementById('car-tbody');
    if (!cars || cars.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" class="empty-row">No matching vehicles found.</td></tr>';
        return;
    }

    tbody.innerHTML = '';
    cars.forEach((car) => {
        const tr = document.createElement('tr');
        const dateText = car.rented && car.dates
            ? `${escapeHtml(car.dates.begin)} → ${escapeHtml(car.dates.end)}`
            : (car.rented ? 'Active rental' : '—');

        const deleteDisabled = car.rented ? 'disabled title="Return the car before removing it"' : '';

        tr.innerHTML = `
            <td><span class="plate-code">${escapeHtml(car.plateNumber)}</span></td>
            <td>
                <span class="vehicle-brand">${escapeHtml(car.brand)}</span>
                <span class="vehicle-model">${escapeHtml(car.model || '')}</span>
            </td>
            <td class="rate-cell">€${car.price} / day</td>
            <td>
                <span class="badge ${car.rented ? 'badge-rented' : 'badge-available'}">
                    ${car.rented ? 'Rented' : 'Available'}
                </span>
            </td>
            <td class="dates-cell ${car.rented ? '' : 'dates-muted'}">${dateText}</td>
            <td class="col-actions">
                <div class="row-actions">
                    ${car.rented
                        ? '<button class="btn btn-return" data-action="return" type="button">Return</button>'
                        : '<button class="btn btn-primary" data-action="rent" type="button">Rent</button>'
                    }
                    <button class="btn btn-danger-outline" data-action="delete" type="button" ${deleteDisabled}>Delete</button>
                </div>
            </td>
        `;

        if (car.rented) {
            tr.querySelector('[data-action="return"]').addEventListener('click', () => returnCar(car.plateNumber));
        } else {
            tr.querySelector('[data-action="rent"]').addEventListener('click', () => openRentModal(car));
            tr.querySelector('[data-action="delete"]').addEventListener('click', () => openDeleteModal(car));
        }

        tbody.appendChild(tr);
    });
}

function openRentModal(car) {
    document.getElementById('rent-plate').value = car.plateNumber;
    document.getElementById('rent-car-info').textContent =
        `${car.brand} ${car.model || ''} (${car.plateNumber}) — €${car.price}/day`.trim();

    const today = new Date();
    const endDay = new Date(today.getTime() + 4 * 24 * 60 * 60 * 1000);
    document.getElementById('rent-begin').value = toIsoDate(today);
    document.getElementById('rent-end').value = toIsoDate(endDay);
    hideFormError('rent-error');
    openModal('rent-modal');
    refreshRentQuote();
}

async function refreshRentQuote() {
    const plate = document.getElementById('rent-plate').value;
    const beginIso = document.getElementById('rent-begin').value;
    const endIso = document.getElementById('rent-end').value;
    const quoteBox = document.getElementById('rent-quote-box');

    if (!plate || !beginIso || !endIso || endIso < beginIso) {
        quoteBox.classList.add('hidden');
        return;
    }

    const params = new URLSearchParams({
        begin: toSlashDate(beginIso),
        end: toSlashDate(endIso)
    });
    try {
        const quote = await callApi('GET', `/cars/${encodeURIComponent(plate)}/quote?${params}`, null, false);
        const discountInfo = quote.discountPercent > 0 ? ` · ${quote.discountPercent}% long-stay discount` : '';
        quoteBox.textContent = `Estimated total: €${quote.totalPrice} (${quote.days} days${discountInfo}) — via ${quote.via}`;
        quoteBox.classList.remove('hidden');
    } catch {
        quoteBox.classList.add('hidden');
    }
}

async function submitRent(event) {
    event.preventDefault();
    const plate = document.getElementById('rent-plate').value;
    const beginIso = document.getElementById('rent-begin').value;
    const endIso = document.getElementById('rent-end').value;

    if (!beginIso || !endIso || endIso < beginIso) {
        showFormError('rent-error', 'End date must be on or after start date.');
        return;
    }

    const payload = {
        begin: toSlashDate(beginIso),
        end: toSlashDate(endIso)
    };

    try {
        await callApi('PUT', `/cars/${encodeURIComponent(plate)}?rent=true`, payload, true);
        closeModal('rent-modal');
        showToast(`Car ${plate} rented (${payload.begin} → ${payload.end})`);
        await loadCars(false);
        await loadBookings(false);
    } catch (err) {
        showFormError('rent-error', err.message);
    }
}

async function returnCar(plate) {
    try {
        await callApi('PUT', `/cars/${encodeURIComponent(plate)}?rent=false`, null, true);
        showToast(`Car ${plate} returned`);
        await loadCars(false);
        await loadBookings(false);
    } catch (err) {
        showToast(err.message, true);
    }
}

async function submitAddCar(event) {
    event.preventDefault();
    hideFormError('add-error');

    const payload = {
        plateNumber: document.getElementById('add-plate').value.trim(),
        brand: document.getElementById('add-brand').value.trim(),
        model: document.getElementById('add-model').value.trim(),
        price: Number(document.getElementById('add-price').value)
    };

    try {
        await callApi('POST', '/cars', payload, true);
        closeModal('add-modal');
        showToast(`Car ${payload.plateNumber} added`);
        await loadCars(false);
    } catch (err) {
        showFormError('add-error', err.message);
    }
}

function openDeleteModal(car) {
    pendingDeletePlate = car.plateNumber;
    document.getElementById('delete-message').textContent =
        `Remove ${car.brand} ${car.model || ''} (${car.plateNumber}) from the fleet?`;
    openModal('delete-modal');
}

async function confirmDeleteCar() {
    if (!pendingDeletePlate) {
        return;
    }
    const plate = pendingDeletePlate;
    try {
        await callApi('DELETE', `/cars/${encodeURIComponent(plate)}`, null, true);
        closeModal('delete-modal');
        pendingDeletePlate = null;
        showToast(`Car ${plate} removed`);
        await loadCars(false);
    } catch (err) {
        closeModal('delete-modal');
        showToast(err.message, true);
    }
}

function toIsoDate(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

function toSlashDate(isoDate) {
    const [year, month, day] = isoDate.split('-');
    return `${day}/${month}/${year}`;
}

function openModal(id) {
    document.getElementById(id).classList.remove('hidden');
}

function closeModal(id) {
    document.getElementById(id).classList.add('hidden');
}

function showFormError(id, message) {
    const el = document.getElementById(id);
    el.textContent = message;
    el.classList.remove('hidden');
}

function hideFormError(id) {
    const el = document.getElementById(id);
    el.textContent = '';
    el.classList.add('hidden');
}

function showToast(message, isError = false) {
    const toast = document.getElementById('toast');
    toast.textContent = message;
    toast.className = `toast ${isError ? 'error' : ''}`.trim();
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => {
        toast.classList.add('hidden');
    }, 3000);
}

function escapeHtml(value) {
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}
