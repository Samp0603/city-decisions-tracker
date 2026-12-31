const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");
const source = name => fs.readFileSync(path.join(__dirname, "..", "js", name), "utf8");
function setup() {
    const calls = [], elements = new Map();
    const make = () => ({
        hidden: false, disabled: false, textContent: "", children: [], events: {},
        classList: {toggle() {}, add() {}},
        addEventListener(name, fn) { this.events[name] = fn; },
        replaceChildren(...children) { this.children = children; },
        append(...children) { this.children.push(...children); },
        querySelectorAll() { return [make()]; }
    });
    const get = id => { if (!elements.has(id)) elements.set(id, make()); return elements.get(id); };
    const responses = {};
    let formFields = {};
    class FakeFormData extends Map {
        constructor() { super(Object.entries(formFields)); }
    }
    const context = vm.createContext({document: {getElementById:get, createElement:make, querySelectorAll:()=>[]},
        window: {location:{}}, Headers, URL, URLSearchParams, FormData:FakeFormData,
        fetch: async (url, options) => {
            calls.push({url, options});
            const configured = responses[url];
            const result = typeof configured === "function" ? await configured(url, options) : configured;
            assert.ok(result, "Unexpected request: " + url);
            return {ok: result.status < 400, status:result.status, text:async()=>result.raw ?? JSON.stringify(result.body)};
        }
    });
    responses["/api/auth/session"] = {status:200,body:{authenticated:true,roles:["ROLE_REVIEWER"]}};
    responses["/api/auth/csrf"] = {status:200,body:{headerName:"X-CSRF-TOKEN",token:"test-token"}};
    responses["/api/documents"] = {status:201,body:{success:true,documentId:7,meetingId:4,extractionState:"extracted",duplicate:false}};
    responses["/api/documents/7/pages"] = {status:200,body:{documentId:7,extractionState:"extracted",pages:[{pageNumber:1,text:"Fixture text"}]}};
    vm.runInContext(source("api.js"), context);
    vm.runInContext(source("upload.js"), context);
    return {get, calls, responses, context, submit: async overrides => {
        formFields = {city:"Dublin",meetingDate:"2026-12-01",officialUrl:"https://example.org/agenda.pdf",
            documentType:"agenda",file:{name:"agenda.pdf",size:100},stableSourceId:"",meetingSourceUrl:"",...overrides};
        await get("uploadForm").events.submit({preventDefault(){},currentTarget:get("uploadForm")});
    }};
}
test("no identity prevents upload", async () => {
    const s = setup(); await s.submit({});
    assert.match(s.get("message").textContent,/stable source ID or meeting source URL/);
    assert.ok(!s.calls.some(c=>c.url==="/api/documents"));
});
test("stable ID sends CSRF-protected multipart and retrieves matching pages", async () => {
    const s = setup(); await s.submit({stableSourceId:"meeting-1"});
    const req = s.calls.find(c=>c.url==="/api/documents");
    assert.equal(req.options.body.get("stableSourceId"),"meeting-1");
    assert.equal(req.options.body.has("meetingSourceUrl"),false);
    assert.equal(req.options.headers.get("X-CSRF-TOKEN"),"test-token");
    assert.equal(req.options.headers.has("Content-Type"),false);
    assert.equal(req.options.credentials,"same-origin");
    assert.equal(s.get("uploadIdentity").textContent,"Document #7 · Meeting #4");
    assert.match(s.get("reviewLink").href,/documentId=7/);
    assert.ok(s.calls.some(c=>c.url==="/api/documents/7/pages"));
    assert.equal(s.get("pages").children[1].children[1].textContent,"Fixture text");
});
test("URL fallback and refresh use pages endpoint only", async () => {
    const s=setup(); await s.submit({meetingSourceUrl:"https://example.org/meeting"});
    const req=s.calls.find(c=>c.url==="/api/documents");
    assert.equal(req.options.body.get("meetingSourceUrl"),"https://example.org/meeting");
    assert.equal(req.options.body.has("stableSourceId"),false);
    await s.get("refresh").events.click();
    assert.equal(s.calls.filter(c=>c.url==="/api/documents/7/pages").length,2);
    assert.ok(!s.calls.some(c=>c.url==="/api/documents/7"));
});
test("same association duplicate and conflict are distinguished", async () => {
    const s=setup(); s.responses["/api/documents"].status=200;
    s.responses["/api/documents"].body.duplicate=true;
    await s.submit({stableSourceId:"meeting-1"});
    assert.match(s.get("extraction").textContent,/Duplicate/);
    s.responses["/api/documents"]={status:409,body:{code:"DOCUMENT_CONTENT_CONFLICT",message:"Conflict"}};
    await s.submit({stableSourceId:"meeting-1"});
    assert.match(s.get("message").textContent,/unchanged/);
    assert.equal(s.get("reviewLink").hidden,true);
});
test("meeting identity conflict and credentialed URLs are rejected", async () => {
    const s=setup(); s.responses["/api/documents"]={status:409,body:{code:"MEETING_IDENTITY_CONFLICT",message:"Conflict"}};
    await s.submit({stableSourceId:"meeting-1",meetingSourceUrl:"https://example.org/meeting"});
    assert.match(s.get("message").textContent,/conflict/);
    const req=s.calls.find(c=>c.url==="/api/documents");
    assert.equal(req.options.body.get("meetingSourceUrl"),"https://example.org/meeting");
    const count=s.calls.length;
    await s.submit({meetingSourceUrl:"https://user:pass@example.org/meeting"});
    assert.equal(s.calls.length,count);
});
test("invalid login preserves actual backend message and HTTP status", async () => {
    const s=setup();
    s.responses["/api/auth/login"]={status:401,body:{code:"UNAUTHORIZED",message:"Invalid username or password."}};
    await assert.rejects(vm.runInContext('api("/auth/login", {method:"POST",body:{username:"reviewer",password:"bad"}})',s.context),
        error=>error.status===401 && error.message==="Invalid username or password.");
});
