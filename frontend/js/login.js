// Handle Reviewer Login

$("loginForm").addEventListener(
    "submit",
    async function (event) {

        event.preventDefault();

        const form = event.currentTarget;

        const button = form.querySelector("button");

        button.disabled = true;

        // Retrieve Login Credentials

        const credentials = Object.fromEntries(
            new FormData(form)
        );

        message("Signing in...");

        try {

            // Send Login Request

            await api("/auth/login", {

                method: "POST",

                body: credentials
            });

            // Reset CSRF Token After Login

            csrf = null;

            // Verify Reviewer Session

            const session = await api("/auth/session");

            if (!session.authenticated ||
                !session.roles?.includes("ROLE_REVIEWER")) {

                throw new Error(
                    "Reviewer access is required."
                );
            }

            // Redirect to Upload Screen

            window.location.href = "upload.html";

        } catch (error) {

            fail(error);

        } finally {

            button.disabled = false;
        }
    }
);