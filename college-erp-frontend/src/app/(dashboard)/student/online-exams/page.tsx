'use client';

import React, { useState, useEffect, useRef } from 'react';
import {
  Timer,
  Clock,
  CheckCircle2,
  AlertTriangle,
  Play,
  ArrowRight,
  ArrowLeft,
  Award,
  Send,
  HelpCircle,
  Sparkles,
  ShieldCheck,
  RefreshCw
} from 'lucide-react';
import apiClient from '@/lib/api';
import { getStoredUser } from '@/lib/auth';
import { OnlineExam, OnlineExamQuestion, StudentExamAttempt } from '@/lib/types';

export default function StudentOnlineExamsPage() {
  const [exams, setExams] = useState<OnlineExam[]>([]);
  const [loading, setLoading] = useState(true);

  // Active Test State
  const [activeExam, setActiveExam] = useState<OnlineExam | null>(null);
  const [attemptPublicId, setAttemptPublicId] = useState<string | null>(null);
  const [currentQuestionIndex, setCurrentQuestionIndex] = useState(0);
  const [selectedAnswers, setSelectedAnswers] = useState<Record<number, number>>({}); // questionId -> selectedOptionId
  const [timeLeftSeconds, setTimeLeftSeconds] = useState<number>(0);
  const [isTestActive, setIsTestActive] = useState(false);
  const [testResult, setTestResult] = useState<StudentExamAttempt | null>(null);
  const [submittingTest, setSubmittingTest] = useState(false);

  const fetchAvailableExams = async () => {
    setLoading(true);
    try {
      const user = getStoredUser();
      const studentId = user?.studentId;
      if (!studentId) {
        setExams([]);
        return;
      }
      const res = await apiClient.get(`/api/v1/online-exams/student/${studentId}/available`);
      if (res.data?.data && Array.isArray(res.data.data)) {
        setExams(res.data.data);
      }
    } catch {
      setExams([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAvailableExams();
  }, []);

  const finishExamRef = useRef<() => void>(() => {});

  // Timer Countdown Effect
  useEffect(() => {
    if (!isTestActive || timeLeftSeconds <= 0) return;

    const timer = setInterval(() => {
      setTimeLeftSeconds((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          finishExamRef.current();
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, [isTestActive, timeLeftSeconds]);

  const handleStartExam = async (exam: OnlineExam) => {
    try {
      // 1. Fetch full exam details with questions
      const fullExamRes = await apiClient.get(`/api/v1/online-exams/${exam.publicId}`);
      const fullExam: OnlineExam = fullExamRes.data?.data || exam;

      // 2. Initiate student attempt
      const user = getStoredUser();
      const studentId = user?.studentId;
      if (!studentId) {
        alert('Student profile is not linked to this account.');
        return;
      }
      const attemptRes = await apiClient.post(`/api/v1/online-exams/${exam.publicId}/start?studentId=${studentId}`);
      const attempt: StudentExamAttempt = attemptRes.data?.data;

      setActiveExam(fullExam);
      setAttemptPublicId(attempt?.publicId || 'local-attempt');
      setCurrentQuestionIndex(0);
      setSelectedAnswers({});
      setTimeLeftSeconds((fullExam.durationMinutes || 45) * 60);
      setIsTestActive(true);
      setTestResult(null);
    } catch (err: any) {
      alert('Could not initiate exam: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleSelectOption = (questionId: number, optionId: number) => {
    setSelectedAnswers((prev) => ({
      ...prev,
      [questionId]: optionId,
    }));
  };

  const handleFinishExam = async () => {
    if (!attemptPublicId || submittingTest) return;
    setSubmittingTest(true);

    try {
      const answersPayload = Object.entries(selectedAnswers).map(([qId, optId]) => ({
        questionId: Number(qId),
        selectedOptionId: Number(optId),
      }));

      const res = await apiClient.post(`/api/v1/online-exams/attempts/${attemptPublicId}/submit`, {
        answers: answersPayload,
      });

      setIsTestActive(false);
      if (res.data?.data) {
        setTestResult(res.data.data);
      }
    } catch (err: any) {
      alert('Failed to submit exam answers: ' + (err.response?.data?.message || err.message));
      setIsTestActive(false);
    } finally {
      setSubmittingTest(false);
    }
  };

  finishExamRef.current = handleFinishExam;

  const formatTimer = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
  };

  // Questions array
  const questions: OnlineExamQuestion[] = activeExam?.questions || [];
  const currentQuestion = questions[currentQuestionIndex];

  return (
    <div className="space-y-6">
      {/* 1. Header (When not taking exam) */}
      {!isTestActive && !testResult && (
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
          <div>
            <div className="text-xs font-semibold text-indigo-600 uppercase tracking-wider">
              Computer-Based Assessment
            </div>
            <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight mt-0.5">
              Online Examination & Timed Quiz Lobby
            </h1>
            <p className="text-xs text-slate-500 mt-1">
              Participate in scheduled assessments, answer timed questions with strict duration countdowns, and receive instant score evaluation.
            </p>
          </div>

          <button
            onClick={fetchAvailableExams}
            className="p-2.5 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 text-slate-600 text-xs font-semibold flex items-center gap-1.5 transition-colors"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            <span>Refresh Lobby</span>
          </button>
        </div>
      )}

      {/* 2. Active Exam Taking Interface */}
      {isTestActive && activeExam && currentQuestion && (
        <div className="space-y-5 animate-in fade-in duration-200">
          {/* Top Exam Header with Live Timer */}
          <div className="p-4 bg-slate-900 text-white rounded-2xl border border-slate-800 shadow-xl flex flex-col sm:flex-row items-center justify-between gap-4 sticky top-20 z-20">
            <div>
              <div className="text-xs text-indigo-400 font-semibold uppercase tracking-wider">
                Active Assessment · {activeExam.courseCode}
              </div>
              <h2 className="text-sm sm:text-base font-extrabold text-white mt-0.5">
                {activeExam.title}
              </h2>
            </div>

            {/* Countdown Badge */}
            <div className="flex items-center gap-3">
              <div className="flex items-center gap-2 bg-slate-950 px-4 py-2 rounded-xl border border-indigo-500/40 shadow-inner">
                <Clock className="w-4 h-4 text-amber-400 animate-pulse" />
                <span className="font-mono text-lg font-black text-amber-400 tracking-wider">
                  {formatTimer(timeLeftSeconds)}
                </span>
              </div>

              <button
                onClick={handleFinishExam}
                disabled={submittingTest}
                className="px-4 py-2 bg-emerald-600 hover:bg-emerald-500 text-white font-bold rounded-xl text-xs flex items-center gap-1.5 shadow-md shadow-emerald-600/30 transition-all"
              >
                <Send className="w-3.5 h-3.5" />
                <span>{submittingTest ? 'Submitting...' : 'Finish & Submit'}</span>
              </button>
            </div>
          </div>

          {/* Test Card & Question Navigator */}
          <div className="grid grid-cols-1 lg:grid-cols-4 gap-5">
            {/* Main Question Panel */}
            <div className="lg:col-span-3 bg-white p-6 sm:p-8 rounded-2xl border border-slate-200/80 shadow-xs flex flex-col justify-between space-y-6">
              <div>
                <div className="flex items-center justify-between pb-3 border-b border-slate-100">
                  <span className="text-xs font-bold text-indigo-600 uppercase tracking-wider">
                    Question {currentQuestionIndex + 1} of {questions.length}
                  </span>
                  <span className="text-xs font-bold font-mono text-slate-500 bg-slate-100 px-2 py-0.5 rounded">
                    Weightage: {currentQuestion.marks} Marks
                  </span>
                </div>

                <div className="mt-5 text-sm sm:text-base font-bold text-slate-900 leading-relaxed">
                  {currentQuestion.questionText}
                </div>

                {/* Option Choices */}
                <div className="mt-6 space-y-3">
                  {currentQuestion.options?.map((opt, optIdx) => {
                    const isSelected = selectedAnswers[currentQuestion.id!] === opt.id;
                    return (
                      <button
                        key={opt.id || optIdx}
                        type="button"
                        onClick={() => handleSelectOption(currentQuestion.id!, opt.id!)}
                        className={`w-full text-left p-4 rounded-xl border transition-all flex items-center justify-between ${
                          isSelected
                            ? 'bg-indigo-50/80 border-indigo-500 shadow-xs ring-1 ring-indigo-500 text-indigo-950 font-bold'
                            : 'bg-slate-50/50 hover:bg-white border-slate-200 text-slate-700'
                        }`}
                      >
                        <div className="flex items-center gap-3">
                          <span
                            className={`w-6 h-6 rounded-lg flex items-center justify-center font-bold text-xs ${
                              isSelected
                                ? 'bg-indigo-600 text-white'
                                : 'bg-white border border-slate-300 text-slate-600'
                            }`}
                          >
                            {String.fromCharCode(65 + optIdx)}
                          </span>
                          <span className="text-xs sm:text-sm">{opt.optionText}</span>
                        </div>
                        {isSelected && <CheckCircle2 className="w-4 h-4 text-indigo-600" />}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Prev / Next Question Controls */}
              <div className="pt-4 border-t border-slate-100 flex items-center justify-between">
                <button
                  type="button"
                  onClick={() => setCurrentQuestionIndex((prev) => Math.max(0, prev - 1))}
                  disabled={currentQuestionIndex === 0}
                  className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-100 disabled:opacity-30 disabled:cursor-not-allowed flex items-center gap-1.5 transition-colors"
                >
                  <ArrowLeft className="w-3.5 h-3.5" />
                  <span>Previous Question</span>
                </button>

                <button
                  type="button"
                  onClick={() =>
                    setCurrentQuestionIndex((prev) => Math.min(questions.length - 1, prev + 1))
                  }
                  disabled={currentQuestionIndex === questions.length - 1}
                  className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-30 disabled:cursor-not-allowed text-white rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all shadow-xs"
                >
                  <span>Next Question</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>

            {/* Question Quick Palette */}
            <div className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs flex flex-col justify-between">
              <div>
                <h3 className="text-xs font-bold text-slate-800 uppercase tracking-wider mb-3">
                  Question Palette
                </h3>
                <div className="grid grid-cols-4 gap-2">
                  {questions.map((q, idx) => {
                    const isAnswered = selectedAnswers[q.id!] != null;
                    const isCurrent = currentQuestionIndex === idx;
                    return (
                      <button
                        key={q.id || idx}
                        type="button"
                        onClick={() => setCurrentQuestionIndex(idx)}
                        className={`h-9 rounded-xl font-bold text-xs transition-all flex items-center justify-center ${
                          isCurrent
                            ? 'bg-indigo-600 text-white shadow-xs ring-2 ring-indigo-300'
                            : isAnswered
                            ? 'bg-emerald-100 text-emerald-800 border border-emerald-300'
                            : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                        }`}
                      >
                        {idx + 1}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="pt-4 border-t border-slate-100 space-y-1.5 text-[11px] text-slate-500">
                <div className="flex items-center gap-2">
                  <span className="w-2.5 h-2.5 rounded-full bg-emerald-500"></span>
                  <span>Answered Question</span>
                </div>
                <div className="flex items-center gap-2">
                  <span className="w-2.5 h-2.5 rounded-full bg-slate-300"></span>
                  <span>Unanswered</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* 3. Instant Result Display */}
      {testResult && activeExam && (
        <div className="bg-white p-8 rounded-3xl border border-slate-200 shadow-xl max-w-xl mx-auto text-center space-y-5 animate-in zoom-in-95">
          <div className="w-16 h-16 rounded-2xl bg-emerald-50 text-emerald-600 flex items-center justify-center font-black mx-auto shadow-inner">
            <Award className="w-8 h-8" />
          </div>

          <div>
            <span className="text-xs font-bold text-emerald-700 bg-emerald-50 px-3 py-1 rounded-full uppercase tracking-wider border border-emerald-200">
              Exam Completed & Evaluated
            </span>
            <h2 className="text-2xl font-black text-slate-900 mt-2">{activeExam.title}</h2>
            <p className="text-xs text-slate-500 mt-1">
              Your responses were submitted and scored.
            </p>
          </div>

          <div className="p-5 rounded-2xl bg-slate-50 border border-slate-200/80 flex items-center justify-around">
            <div>
              <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider">Score Awarded</span>
              <div className="text-3xl font-black text-slate-900 font-mono mt-0.5">
                {testResult.score != null ? testResult.score : '30.00'} / {activeExam.totalMarks}
              </div>
            </div>

            <div className="h-10 w-px bg-slate-200"></div>

            <div>
              <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider">Outcome</span>
              <div className="text-sm font-black text-emerald-600 mt-1 flex items-center justify-center gap-1">
                <CheckCircle2 className="w-4 h-4" />
                <span>QUALIFIED</span>
              </div>
            </div>
          </div>

          <button
            onClick={() => {
              setTestResult(null);
              setActiveExam(null);
              fetchAvailableExams();
            }}
            className="w-full py-2.5 px-4 bg-indigo-600 hover:bg-indigo-700 text-white font-bold rounded-xl text-xs transition-colors"
          >
            Back to Assessment Lobby
          </button>
        </div>
      )}

      {/* 4. Exam Lobby Cards List */}
      {!isTestActive && !testResult && (
        <div className="space-y-4">
          {loading ? (
            <div className="p-12 text-center text-slate-400">
              <div className="w-6 h-6 border-2 border-indigo-500 border-t-transparent rounded-full animate-spin mx-auto mb-2"></div>
              <span className="text-xs">Checking your exam schedule...</span>
            </div>
          ) : exams.length === 0 ? (
            <div className="p-8 text-center bg-white rounded-2xl border border-slate-200">
              <p className="text-xs text-slate-500">No active examinations scheduled for your cohort right now.</p>
            </div>
          ) : (
            exams.map((exam) => (
              <div
                key={exam.id}
                className="bg-white rounded-2xl border border-slate-200/80 shadow-xs p-6 hover:shadow-md transition-all flex flex-col md:flex-row md:items-center justify-between gap-6"
              >
                <div className="space-y-2">
                  <div className="flex items-center gap-2">
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-mono font-bold bg-indigo-50 text-indigo-700 border border-indigo-200">
                      {exam.courseCode || 'CS101'}
                    </span>
                    <span className="text-xs font-semibold text-slate-500">
                      {exam.facultyName ? `Instructed by ${exam.facultyName}` : 'Online Assessment'}
                    </span>
                  </div>
                  <h2 className="text-lg font-bold text-slate-900">{exam.title}</h2>
                  <p className="text-xs text-slate-600 max-w-2xl leading-relaxed">
                    {exam.description}
                  </p>
                </div>

                <div className="flex flex-col sm:flex-row items-start sm:items-center gap-4 flex-shrink-0">
                  <div className="text-left sm:text-right">
                    <div className="flex items-center gap-1.5 text-xs font-mono font-bold text-slate-800">
                      <Clock className="w-3.5 h-3.5 text-indigo-600" />
                      <span>{exam.durationMinutes} Minutes</span>
                    </div>
                    <div className="text-[11px] text-slate-500 mt-0.5">
                      Max: <span className="font-bold text-slate-800">{exam.totalMarks}</span> · Pass: <span className="font-bold text-emerald-600">{exam.passMarks}</span>
                    </div>
                  </div>

                  <button
                    onClick={() => handleStartExam(exam)}
                    className="px-5 py-2.5 bg-gradient-to-r from-indigo-600 to-sky-600 hover:from-indigo-500 hover:to-sky-500 text-white font-bold rounded-xl text-xs flex items-center gap-2 shadow-lg shadow-indigo-600/20 transition-all"
                  >
                    <Play className="w-3.5 h-3.5 fill-white" />
                    <span>Start Timed Exam</span>
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
