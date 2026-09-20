import { useEffect, useState } from 'react'
import { DatePicker } from '../../components/ui/DatePicker'
import { copyScheduleWeek, preflightScheduleWeek, type SchedulePreflightResponse } from '../api/schedulingV2'
import { getApiErrorMessage } from '../api/getApiErrorMessage'
import { useFeedback } from '../../components/ui/FeedbackProvider'

type Props = { branchId: string | null; selectedDate: Date; onChanged: () => void }
const dateValue = (date: Date) => `${date.getFullYear()}-${String(date.getMonth()+1).padStart(2,'0')}-${String(date.getDate()).padStart(2,'0')}`

export function SchedulingV2Panel({ branchId, selectedDate, onChanged }: Props) {
    const { notify, confirm } = useFeedback()
    const [destinationDate, setDestinationDate] = useState(dateValue(new Date(selectedDate.getTime() + 7*86400000)))
    const [preflight, setPreflight] = useState<SchedulePreflightResponse | null>(null)
    const [loading, setLoading] = useState(false)
    useEffect(() => setDestinationDate(dateValue(new Date(selectedDate.getTime() + 7*86400000))), [selectedDate])

    async function runPreflight() {
        if (!branchId) return
        setLoading(true)
        try {
            setPreflight(await preflightScheduleWeek({branchId, localDateTime: `${dateValue(selectedDate)}T12:00:00`}))
        } catch (error) {
            notify({tone:'error', title:'Unable to run preflight', message:getApiErrorMessage(error,'Schedule preflight failed.')})
        } finally { setLoading(false) }
    }
    async function copyWeek() {
        if (!branchId) return
        const ok = await confirm({title:'Copy schedule week?', description:`Copy the selected week into the week containing ${destinationDate}. Copied shifts are created as drafts. Ineligible assignments are removed instead of forcing an invalid schedule.`, confirmLabel:'Copy week'})
        if (!ok) return
        setLoading(true)
        try {
            const result = await copyScheduleWeek({branchId, sourceLocalDateTime:`${dateValue(selectedDate)}T12:00:00`, destinationLocalDateTime:`${destinationDate}T12:00:00`})
            notify({tone: result.assignmentsRemoved ? 'info':'success', title:'Week copied', message:`${result.copiedShifts} shift(s) copied. ${result.assignmentsPreserved} assignment(s) preserved; ${result.assignmentsRemoved} removed for eligibility.`})
            onChanged()
        } catch (error) {
            notify({tone:'error', title:'Unable to copy week', message:getApiErrorMessage(error,'Copy Week failed.')})
        } finally { setLoading(false) }
    }

    return <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-xs">
        <div className="flex flex-col gap-4 xl:flex-row xl:items-end xl:justify-between">
            <div>
                <h2 className="text-base font-semibold text-gray-900">Scheduling Intelligence</h2>
                <p className="mt-1 text-sm text-gray-600">Validate publication readiness and copy an operational week safely.</p>
            </div>
            <div className="flex flex-wrap items-end gap-3">
                <button type="button" disabled={!branchId || loading} onClick={runPreflight} className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50">{loading ? 'Working…':'Run Preflight'}</button>
                <div className="min-w-44"><DatePicker value={destinationDate} onChange={setDestinationDate} ariaLabel="Copy destination week" /></div>
                <button type="button" disabled={!branchId || loading || !destinationDate} onClick={copyWeek} className="h-10 rounded-lg bg-gray-900 px-4 text-sm font-semibold text-white hover:bg-gray-800 disabled:opacity-50">Copy Week</button>
            </div>
        </div>
        {preflight && <div className="mt-5 border-t border-gray-100 pt-4">
            <div className="flex flex-wrap gap-3 text-sm"><Metric label="Shifts" value={preflight.totalShifts}/><Metric label="Draft" value={preflight.draftShifts}/><Metric label="Blockers" value={preflight.blockingIssues}/><Metric label="Warnings" value={preflight.warnings}/><span className={`rounded-full px-3 py-1 font-semibold ${preflight.readyToPublish?'bg-green-50 text-green-700':'bg-red-50 text-red-700'}`}>{preflight.readyToPublish?'Ready to publish':'Action required'}</span></div>
            {preflight.issues.length > 0 && <div className="mt-4 max-h-52 overflow-auto rounded-lg border border-gray-200"><table className="w-full text-left text-sm"><thead className="bg-gray-50 text-xs uppercase text-gray-500"><tr><th className="px-3 py-2">Severity</th><th className="px-3 py-2">Issue</th><th className="px-3 py-2">Shift</th></tr></thead><tbody>{preflight.issues.map((issue,index)=><tr key={`${issue.shiftId}-${issue.code}-${index}`} className="border-t border-gray-100"><td className="px-3 py-2 font-medium">{issue.severity}</td><td className="px-3 py-2"><div className="font-medium text-gray-900">{issue.code}</div><div className="text-gray-600">{issue.message}</div></td><td className="px-3 py-2 font-mono text-xs text-gray-500">{issue.shiftId.slice(0,8)}</td></tr>)}</tbody></table></div>}
        </div>}
    </div>
}
function Metric({label,value}:{label:string;value:number}) { return <span className="rounded-lg bg-gray-50 px-3 py-1.5"><span className="text-gray-500">{label}: </span><strong className="text-gray-900">{value}</strong></span> }
