import { useEffect, useState, useCallback } from 'react'
import { allocationApi, reallocationApi } from '../../api/allocation'
import TiltCard from '../../components/TiltCard'
import StudentProfileHeader from '../../components/StudentProfileHeader'

export default function StudentStatusPage() {
  const [status, setStatus] = useState(null)
  const [offers, setOffers] = useState([])
  const [loading, setLoading] = useState(true)
  const [actionMessage, setActionMessage] = useState(null)
  const [confirmingDrop, setConfirmingDrop] = useState({})

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const [statusRes, offersRes] = await Promise.all([
        allocationApi.myStatus(),
        reallocationApi.getPendingOffers(),
      ])
      setStatus(statusRes.data)
      setOffers(offersRes.data)
    } catch {
      setActionMessage({ type: 'error', text: 'Failed to load your status. Please refresh.' })
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadData()
  }, [loadData])

  async function handleDrop(electiveId) {
    setActionMessage(null)
    try {
      await reallocationApi.dropMySeat(electiveId)
      setActionMessage({ type: 'success', text: 'You have dropped your seat.' })
      setConfirmingDrop((prev) => ({ ...prev, [electiveId]: false }))
      await loadData()
    } catch (err) {
      setActionMessage({ type: 'error', text: err.response?.data?.message || 'Failed to drop seat.' })
      setConfirmingDrop((prev) => ({ ...prev, [electiveId]: false }))
    }
  }

  async function handleAcceptOffer(offerId) {
    setActionMessage(null)
    try {
      await reallocationApi.acceptOffer(offerId)
      setActionMessage({ type: 'success', text: 'Offer accepted! Your allocation has been updated.' })
      await loadData()
    } catch (err) {
      setActionMessage({ type: 'error', text: err.response?.data?.message || 'Failed to accept offer.' })
    }
  }

  async function handleDeclineOffer(offerId) {
    setActionMessage(null)
    try {
      await reallocationApi.declineOffer(offerId)
      setActionMessage({ type: 'success', text: 'Offer declined.' })
      await loadData()
    } catch (err) {
      setActionMessage({ type: 'error', text: err.response?.data?.message || 'Failed to decline offer.' })
    }
  }

  if (loading) return <div className="page-loading">Loading your status...</div>

  return (
    <div className="page">
      <StudentProfileHeader />

      <h1 style={{ marginTop: '24px' }}>My Allocation Status</h1>

      {actionMessage && <div className={`alert alert-${actionMessage.type}`}>{actionMessage.text}</div>}

      {!status?.hasResult && (
        <div className="panel">
          <p className="empty-state">
            Allocation results are not available yet. Check back after the admin finalizes this cycle's
            allocation.
          </p>
        </div>
      )}

      {status?.hasResult && status.allocations && status.allocations.length > 0 && (
        <div className="allocations-list" style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
          {status.allocations.map((alloc, idx) => (
            <div
              key={idx}
              className={`panel result-panel ${
                alloc.status === 'ALLOCATED' ? 'result-allocated' : 'result-waitlisted'
              }`}
              style={{ position: 'relative' }}
            >
              {alloc.oeSet && (
                <span
                  className="badge badge-primary"
                  style={{
                    position: 'absolute',
                    top: '20px',
                    right: '20px',
                    padding: '6px 12px',
                    borderRadius: '20px',
                    fontSize: '0.85rem',
                    background: 'var(--primary)',
                    color: 'white',
                    fontWeight: 'bold',
                  }}
                >
                  {alloc.oeSet}
                </span>
              )}

              {alloc.status === 'ALLOCATED' ? (
                <>
                  <h2>You've been allocated!</h2>
                  <p className="result-elective">{alloc.electiveTitle}</p>
                  <p className="result-detail" style={{ marginTop: '10px' }}>
                    This was your <strong>#{alloc.rankReceived}</strong> ranked choice.
                  </p>

                  {alloc.canDrop && (
                    <div className="drop-section" style={{ marginTop: '20px' }}>
                      {!confirmingDrop[alloc.electiveId] ? (
                        <button
                          className="btn btn-danger-outline"
                          onClick={() =>
                            setConfirmingDrop((prev) => ({ ...prev, [alloc.electiveId]: true }))
                          }
                        >
                          Drop this seat
                        </button>
                      ) : (
                        <div className="confirm-box" style={{ marginTop: '10px' }}>
                          <p>
                            Are you sure? This cannot be undone, and your seat will be offered to the next
                            waitlisted student.
                          </p>
                          <div style={{ display: 'flex', gap: '10px', marginTop: '10px' }}>
                            <button className="btn btn-danger" onClick={() => handleDrop(alloc.electiveId)}>
                              Yes, drop my seat
                            </button>
                            <button
                              className="btn btn-ghost"
                              onClick={() =>
                                setConfirmingDrop((prev) => ({ ...prev, [alloc.electiveId]: false }))
                              }
                            >
                              Cancel
                            </button>
                          </div>
                        </div>
                      )}
                    </div>
                  )}
                  {!alloc.canDrop && (
                    <p className="field-hint" style={{ marginTop: '20px' }}>
                      The drop window for this allocation cycle has closed.
                    </p>
                  )}
                </>
              ) : (
                <>
                  <h2>Waitlisted</h2>
                  <p style={{ marginTop: '10px' }}>
                    We couldn't allocate you to any of your ranked electives for this set this cycle.
                    You'll be notified automatically if a seat opens up.
                  </p>
                </>
              )}
            </div>
          ))}
        </div>
      )}

      {offers.length > 0 && (
        <div className="panel" style={{ marginTop: '30px' }}>
          <h2>Pending Offers</h2>
          {offers.map((offer) => (
            <TiltCard key={offer.offerId} className="offer-card" maxDegrees={4}>
              <div>
                <strong>{offer.electiveTitle}</strong>
                <p className="field-hint">
                  Respond by {new Date(offer.responseDeadline).toLocaleString()}
                </p>
              </div>
              <div className="offer-actions">
                <button className="btn btn-primary btn-small" onClick={() => handleAcceptOffer(offer.offerId)}>
                  Accept
                </button>
                <button
                  className="btn btn-secondary btn-small"
                  onClick={() => handleDeclineOffer(offer.offerId)}
                >
                  Decline
                </button>
              </div>
            </TiltCard>
          ))}
        </div>
      )}
    </div>
  )
}
