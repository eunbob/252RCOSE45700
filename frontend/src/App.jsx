import { useState, useRef, useEffect } from 'react';
import axios from 'axios';
import ReactMarkdown from 'react-markdown'; // [추가]
import remarkGfm from 'remark-gfm';         // [추가] 표(Table) 지원
import './App.css';

function App() {
  const [messages, setMessages] = useState([
    { 
      sender: 'bot', 
      text: '안녕하세요! 🧑‍💻 백엔드 개발자 취업을 도와주는 AI 면접관입니다.\n\n현재 **SK하이닉스 IT 직무**와 **삼성SDS SW 직무**의 채용 공고 데이터를 기반으로 상담해 드립니다.\n\n희망하는 **기업/직무**를 물어보거나, 본인의 **자소서/스펙**을 입력하면 맞춤형 피드백을 드립니다.'    }
  ]);
  const [input, setInput] = useState('');
  const [sessionId, setSessionId] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const messagesEndRef = useRef(null);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const sendMessage = async () => {
    if (!input.trim()) return;

    const userMsg = { sender: 'user', text: input };
    setMessages(prev => [...prev, userMsg]);
    setInput('');
    setIsLoading(true);

    try {
      const response = await axios.post('/api/chat', {
        sessionId: sessionId,
        message: userMsg.text
      });

      const data = response.data;
      setSessionId(data.sessionId);
      
      const botMsg = { sender: 'bot', text: data.response };
      setMessages(prev => [...prev, botMsg]);

    } catch (error) {
      console.error(error);
      const errorMsg = { sender: 'bot', text: '서버 연결 실패 😭' };
      setMessages(prev => [...prev, errorMsg]);
    } finally {
      setIsLoading(false);
    }
  };

  const handleKeyPress = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      sendMessage();
    }
  };

  return (
    <div className="app-container">
      <div className="main-content">
        <header className="chat-header">
          <h1>🧑‍💻 AI Tech Interviewer</h1>
        </header>

        <div className="chat-window">
          {messages.map((msg, index) => (
            <div key={index} className={`message-bubble ${msg.sender}`}>
              {/* [핵심 수정] 마크다운 렌더러 적용 */}
              <ReactMarkdown 
                remarkPlugins={[remarkGfm]}
                components={{
                  // 링크(출처)를 새 창에서 열리게 하거나 스타일링
                  a: ({node, ...props}) => <a style={{color: '#860038', fontWeight: 'bold'}} {...props} />
                }}
              >
                {msg.text}
              </ReactMarkdown>
            </div>
          ))}
          
          {isLoading && (
            <div className="loading">
              <span>분석 중입니다... 🧠</span>
            </div>
          )}
          <div ref={messagesEndRef} />
        </div>

        <div className="input-area">
          <textarea
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyPress={handleKeyPress}
            placeholder="예: SK하이닉스 IT 직무 우대사항이 뭐야?"
            rows="1"
          />
          <button onClick={sendMessage} disabled={isLoading}>➤</button>
        </div>
      </div>
    </div>
  );
}

export default App;