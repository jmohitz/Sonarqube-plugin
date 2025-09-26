import React, { useState, useRef, useEffect } from 'react';
import ReactDOM from 'react-dom';
import { Handle, Position } from 'reactflow';
import { fetchIssues, fetchSourceCode } from '../APIs/api';
import { useDispatch, useSelector } from 'react-redux';
import { selectProjectKey, selectSourceCode, setSourceCode, setAiSolution } from '../../store/issuesReducer';
import AiFix from '../Description/AiFix';

export default function TooltipNode({ data }) {
  const dispatch = useDispatch();

  const [show, setShow] = useState(false);
  const [showAiFix, setShowAiFix] = useState(false);
  const nodeRef = useRef(null);
  const [issues, setIssues] = useState([]);
  const sourceSnippet = useSelector(selectSourceCode);
  const selectedProject = useSelector(selectProjectKey);
  const [matchedIssue, setMatchedIssue] = useState(null);

  const handleClick = () => {
    const match = issues.find(i =>
      parseInt(i.line) === parseInt(data.full.line) &&
      (
        i.component?.includes(data.full.class.replace(/\./g, '/')) ||
        i.component?.includes(data.full.class.split('.').pop())
      )
    );

    if (match && data.onJumpToIssue) {
      data.onJumpToIssue(match);
    }
  };

  const handleOpenAiFix = () => {
    // 🔥 Clear previous AI response every time popup opens
    dispatch(setAiSolution(null));
    setShowAiFix(true);
  };

  useEffect(() => {
    const handleCode = async () => {
      if (show && issues.length > 0) {
        const filteredIssues = issues.filter(issue => issue.line === data.full.line);
        if (filteredIssues.length > 0) {
          const codeLine = await fetchSourceCode(filteredIssues[0].component, data.full.line);
          dispatch(setSourceCode(codeLine));
        }
      }
    };
    handleCode();
  }, [show]);

  useEffect(() => {
    const fetchIssuesForNode = async () => {
      try {
        if (selectedProject) {
          const _issues = await fetchIssues(selectedProject);
          setIssues(_issues);

          const match = _issues.find(issue =>
            parseInt(issue.line) === parseInt(data.full.line) &&
            (
              issue.component?.includes(data.full.class.replace(/\./g, '/')) ||
              issue.component?.includes(data.full.class.split('.').pop())
            )
          );
          if (match) {
            setMatchedIssue(match);
            const snippet = await fetchSourceCode(match.component, match.line);
            dispatch(setSourceCode(snippet));
          } else {
            setMatchedIssue(null);
          }
        }
      } catch (error) {
        console.error("Error fetching issues:", error);
      }
    };

    fetchIssuesForNode();
  }, [show]);

  return (
    <div
      onMouseEnter={() => setShow(true)}
      onMouseLeave={() => {
        setShow(false);
        setShowAiFix(false);
        dispatch(setSourceCode(""));
        dispatch(setAiSolution(null));  // 🔥 Clear AI fix when closing node
      }}
      style={{ display: 'inline-block', position: 'relative' }}
    >
      {/* NODE */}
      <div
        ref={nodeRef}
        style={{
          padding: 10,
          background: '#fff',
          borderRadius: 8,
          border: '1px solid #ccc',
          fontSize: 12,
          textAlign: 'center',
          zIndex: 1,
        }}
      >
        <Handle type="target" position={Position.Top} id="in" />
        {data.label}
        <Handle type="source" position={Position.Bottom} id="out" />
      </div>

      {/* TOOLTIP */}
      {show && (
        <div
          style={{
            position: 'absolute',
            top: '85%',
            left: '50%',
            transform: 'translateX(-50%)',
            background: '#fff',
            border: '1px solid #ccc',
            borderRadius: '4px',
            padding: '6px 10px',
            fontSize: '14px',
            boxShadow: '0 2px 6px rgba(0,0,0,0.15)',
            marginTop: '8px',
            zIndex: 10000,
            pointerEvents: 'auto',
            width: 'max-content',
            textAlign: 'left'
          }}
        >
          Class: {data.full.class}<br />
          {data.full.codeSnippet}<br />
          <strong>{data.full.message}</strong>
          <br />
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <button
              onClick={handleClick}
              style={btnStyle('#2b4c7e')}
            >
              View More
            </button>
            <button
              onClick={handleOpenAiFix}
              style={btnStyle('#51c9a6')}
            >
              AI Fix
            </button>
          </div>
        </div>
      )}

      {/* AI Fix Popup */}
      {showAiFix && ReactDOM.createPortal(
        <>
          {/* Backdrop */}
          <div
            onClick={() => setShowAiFix(false)}
            style={{
              position: 'fixed',
              top: 0,
              left: 0,
              width: '100vw',
              height: '100vh',
              background: 'rgba(0,0,0,0.4)',
              backdropFilter: 'blur(2px)',
              zIndex: 9998,
            }}
          />

          {/* Centered Popup */}
          <div style={{
            position: 'fixed',
            top: '50%',
            left: '50%',
            transform: 'translate(-50%, -50%)',
            background: 'white',
            border: '1px solid #aaa',
            borderRadius: '10px',
            padding: '15px',
            zIndex: 9999,
            boxShadow: '0px 4px 12px rgba(0,0,0,0.2)',
            minWidth: '400px',
            maxWidth: '500px',
            animation: 'scaleFade 0.25s ease'
          }}>
            <div style={{ textAlign: 'right' }}>
              <button
                onClick={() => setShowAiFix(false)}
                style={{
                  background: 'transparent',
                  border: 'none',
                  fontSize: '16px',
                  cursor: 'pointer',
                  color: '#888'
                }}
              >
                ✖
              </button>
            </div>
            <AiFix sourceSnippet={sourceSnippet} customIssue={matchedIssue} />
          </div>
        </>,
        document.body
      )}
    </div>
  );
}

// 🔥 Button Styling
const btnStyle = (bg) => ({
  marginTop: '8px',
  padding: '5px 10px',
  fontSize: '12px',
  borderRadius: '5px',
  border: `1px solid ${bg}`,
  backgroundColor: bg,
  color: 'white',
  cursor: 'pointer'
});
