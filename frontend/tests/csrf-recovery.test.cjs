const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");

function client(handler) {
    const calls = [];
    const elements = new Map();
    const get = id => {
        if (!elements.has(id)) elements.set(id, {
            hidden: true, classList: {toggle() {}}, addEventListener() {}
        });
        return elements.get(id);
    };
    const context = vm.createContext({
        Headers, FormData, URL, URLSearchParams,
        window: {location: {}},
        document: {getElementById: get, querySelectorAll: () => []},
        fetch: async (url, options) => {
            calls.push({url, options});
            const result = url === "/api/auth/session"
                ? {status: 200, body: {authenticated: true, roles: ["ROLE_REVIEWER"]}}
                : await handler(url, options);
            return {ok: result.status < 400, status: result.status,
                text: async () => result.raw ?? JSON.stringify(result.body)};
        }
    });
    vm.runInContext(fs.readFileSync(path.join(__dirname, "../js/api.js"), "utf8"), context);
    return {calls, get, context, run: code => vm.runInContext(code, context)};
}

test("a stale token refreshes once and replays the same multipart upload", async () => {
    let csrfGets = 0, attempts = 0;
    const c = client((url, options) => {
        if (url === "/api/auth/csrf") return {status: 200,
            body: {headerName: "X-CSRF-TOKEN", token: `token-${++csrfGets}`}};
        assert.equal(url, "/api/documents");
        assert.equal(options.headers.has("Content-Type"), false);
        assert.equal(options.headers.get("X-CSRF-TOKEN"), `token-${attempts + 1}`);
        return ++attempts === 1
            ? {status: 403, body: {code: "CSRF_INVALID"}}
            : {status: 201, body: {documentId: 9}};
    });
    const result = await c.run('api("/documents", {method:"POST",body:new FormData()})');
    assert.equal(result.documentId, 9);
    assert.equal(csrfGets, 2);
    const writes = c.calls.filter(x => x.url === "/api/documents");
    assert.equal(writes.length, 2);
    assert.strictEqual(writes[0].options.body, writes[1].options.body);
});

test("repeated CSRF failures stop after one recovery attempt", async () => {
    let attempts = 0;
    const c = client(url => url === "/api/auth/csrf"
        ? {status: 200, body: {headerName:"X-CSRF-TOKEN",token:"fresh"}}
        : (++attempts, {status: 403, body: {code:"CSRF_INVALID",message:"Rejected"}}));
    await assert.rejects(c.run('api("/reviewer/items/1", {method:"PUT",body:{title:"Draft"}})'),
        error => error.status === 403);
    assert.equal(attempts, 2);
});

for (const status of [401, 403, 409, 500]) {
    test(`HTTP ${status} without CSRF_INVALID is never automatically replayed`, async () => {
        let attempts = 0;
        const c = client(url => url === "/api/auth/csrf"
            ? {status: 200, body: {headerName:"X-CSRF-TOKEN",token:"fresh"}}
            : (++attempts, {status, body: {code:"REQUEST_REJECTED",message:"Rejected"}}));
        await assert.rejects(c.run('api("/reviewer/items/1", {method:"PUT",body:{title:"Draft"}})'),
            error => error.status === status);
        assert.equal(attempts, 1);
    });
}

test("a session that expired during CSRF recovery surfaces HTTP 401", async () => {
    let attempts = 0;
    const c = client(url => url === "/api/auth/csrf"
        ? {status: 200, body: {headerName:"X-CSRF-TOKEN",token:"fresh"}}
        : (++attempts === 1 ? {status:403,body:{code:"CSRF_INVALID"}}
            : {status:401,body:{code:"UNAUTHORIZED",message:"Sign in"}}));
    await assert.rejects(c.run('api("/reviewer/items/1", {method:"PUT",body:{title:"Draft"}})'),
        error => error.status === 401);
    assert.equal(attempts, 2);
});

test("non-JSON server errors retain the real HTTP status", async () => {
    const c = client(() => ({status:500,raw:"<html>Server error</html>"}));
    await assert.rejects(c.run('api("/items")'),
        error => error.status === 500 && /did not return JSON/.test(error.message));
});

test("concurrent writes share the initial CSRF lookup", async () => {
    let csrfGets = 0;
    const c = client(url => url === "/api/auth/csrf"
        ? (++csrfGets, {status:200,body:{headerName:"X-CSRF-TOKEN",token:"fresh"}})
        : {status:200,body:{success:true}});
    await c.run('Promise.all([api("/one",{method:"POST"}),api("/two",{method:"POST"})])');
    assert.equal(csrfGets, 1);
});
