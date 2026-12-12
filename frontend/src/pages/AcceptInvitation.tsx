import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { acceptOrganizationInvitation } from "../api/teamApi";

function AcceptInvitation() {
  const location = useLocation();
  const navigate = useNavigate();

  const [message, setMessage] = useState("Checking your invitation...");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const token = new URLSearchParams(location.search).get("token");
  const accessToken = localStorage.getItem("accessToken");

  useEffect(() => {
    if (!token) {
      setError("Invalid invitation link. No invitation token was found.");
      return;
    }

    if (!accessToken) {
      navigate("/", {
        replace: true,
        state: { from: location },
      });
      return;
    }

    let cancelled = false;

    const acceptInvitation = async () => {
      try {
        setLoading(true);
        setMessage("Accepting your organization invitation...");

        await acceptOrganizationInvitation(token);

        if (!cancelled) {
          setMessage("Invitation accepted successfully!");
        }
      } catch (err: any) {
        if (!cancelled) {
          setError(
            err.response?.data?.message ||
            err.response?.data?.error ||
            "Unable to accept invitation. Please check that you are logged in with the invited email address."
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    acceptInvitation();

    return () => {
      cancelled = true;
    };
  }, [token, accessToken, navigate, location]);

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-950 px-4">
      <div className="w-full max-w-md rounded-2xl border border-gray-800 bg-gray-900 p-8 text-center shadow-xl">
        <h1 className="mb-4 text-2xl font-bold text-white">
          DevFlow Invitation
        </h1>

        {error ? (
          <>
            <p className="mb-6 text-red-400">{error}</p>
            <Link
              to="/dashboard"
              className="inline-block rounded-lg bg-blue-600 px-5 py-2 text-white hover:bg-blue-700"
            >
              Go to Dashboard
            </Link>
          </>
        ) : (
          <>
            <p className="mb-6 text-gray-300">{message}</p>

            {loading && (
              <div className="mx-auto mb-4 h-7 w-7 animate-spin rounded-full border-4 border-gray-600 border-t-blue-500" />
            )}

            {!loading && message === "Invitation accepted successfully!" && (
              <button
                onClick={() => navigate("/dashboard")}
                className="rounded-lg bg-blue-600 px-5 py-2 text-white hover:bg-blue-700"
              >
                Go to Dashboard
              </button>
            )}
          </>
        )}
      </div>
    </div>
  );
}

export default AcceptInvitation;
